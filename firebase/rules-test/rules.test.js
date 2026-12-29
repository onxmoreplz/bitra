// firebase/firestore.rules 를 에뮬레이터에 올려, 앱이 하는 일은 되고 남의 기록에 손대는 일은 막히는지 본다.
// 문서 모양은 앱이 실제로 보내는 것과 같다: core/data 의 FirestoreDocuments·JarDocuments·InviteDocuments 등. 거기를 고치면 여기도 고친다.
// 돌리기: npm ci && npm test (자바 25 이상). 진짜 서버에는 닿지 않는다 (demo- 프로젝트).
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  arrayRemove, arrayUnion, collection, deleteDoc, deleteField, doc, getDoc, getDocs, query,
  runTransaction, serverTimestamp, setLogLevel, setDoc, Timestamp, updateDoc, where, writeBatch,
} from 'firebase/firestore';

const NOW = 1_798_000_000_000;
const HOUR = 3_600_000;
let env;
let ada; // 병을 만든 사람
let ben; // 초대받은 사람
let eve; // 아무 관계 없는 로그인한 사람
let guest; // 로그인하지 않은 사람

before(async () => {
  // 막히는 것이 정상인 시험이 많아, 거절 기록이 결과를 덮지 않게 한다
  setLogLevel('silent');
  env = await initializeTestEnvironment({
    projectId: 'demo-bitra',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
  ada = env.authenticatedContext('ada').firestore();
  ben = env.authenticatedContext('ben').firestore();
  eve = env.authenticatedContext('eve').firestore();
  guest = env.unauthenticatedContext().firestore();
});
beforeEach(() => env.clearFirestore());
after(() => env.cleanup());

const synced = () => ({ updatedAt: NOW, syncedAt: serverTimestamp() });
const habit = (id, more) => ({
  id, title: '물 마시기', subtitle: null, startEpochDay: 20_800, beadStyle: 'WOOD', createdAt: NOW, deletedAt: null,
  jarCapacity: 100, dailyLimit: 3, sealedAtBeads: null, ...synced(), ...more,
});
const bead = (id, habitId, ownerUid, more) => ({
  id, habitId, droppedAt: NOW, restX: null, restY: null, restZ: null, deletedAt: null, note: null, ownerUid, ...synced(), ...more,
});
const diary = (id, more) => ({ id, epochDay: 20_816, body: '오래 걸었다.', createdAt: NOW, deletedAt: null, ...synced(), ...more });
const goal = (id, more) => ({ id, text: '매일 걷기', ...synced(), ...more });
const schedule = (id, more) => ({
  id, epochDay: 20_816, secondOfDay: null, title: '엄마 생신', kind: 'BIRTHDAY', yearly: true, reminder: 'SAME_DAY',
  moreDays: 0, endSecondOfDay: null, createdAt: NOW, deletedAt: null, ...synced(), ...more,
});
const member = (name, color) => ({ displayName: name, color, joinedAt: NOW, leftAt: null, accountDeleted: false });
const jar = (id, more) => ({
  ...habit(id), ownerUid: 'ada', memberUids: ['ada'], members: { ada: member('Ada', 'WOOD') }, ...more,
});
const invite = (more) => ({
  jarId: 'jar', jarTitle: '함께 걷기', inviterName: 'Ada', inviterColor: 'WOOD', beadCount: 3, createdBy: 'ada',
  expiresAt: Timestamp.fromMillis(Date.now() + 48 * HOUR), usedBy: null, ...more,
});

/** 규칙을 거치지 않고 미리 넣어 둔다. */
const given = (path, data) => env.withSecurityRulesDisabled((admin) => setDoc(doc(admin.firestore(), path), data));
const givenSharedJar = () => given('jars/jar', jar('jar', {
  memberUids: ['ada', 'ben'], members: { ada: member('Ada', 'WOOD'), ben: member('Ben', 'WHITE') },
}));

/** 앱의 참여와 같은 묶음: 초대를 썼다고 적고, 병에 나를 더한다. */
const join = (db, uid, code = 'CODE', more = {}) => runTransaction(db, async (t) => {
  t.update(doc(db, 'invites', code), { usedBy: uid, usedAt: serverTimestamp() });
  t.update(doc(db, 'jars/jar'), {
    memberUids: arrayUnion(uid), [`members.${uid}`]: member(uid, 'WHITE'), joinCode: code, syncedAt: serverTimestamp(), ...more,
  });
});
const leave = (db, uid, more = {}) => updateDoc(doc(db, 'jars/jar'), {
  memberUids: arrayRemove(uid), [`members.${uid}.leftAt`]: NOW, syncedAt: serverTimestamp(), ...more,
});

describe('내 기록', () => {
  const kinds = {
    habits: ['h1', habit], beads: ['b1', (id, more) => bead(id, 'h1', null, more)], diaries: ['2026-12-29', diary],
    goals: ['2026-12', goal], schedules: ['s1', schedule],
  };
  for (const [kind, [id, make]] of Object.entries(kinds)) {
    const path = `users/ada/${kind}/${id}`;

    test(`${kind}: 주인은 쓰고 고치고 읽고 지운다`, async () => {
      await assertSucceeds(setDoc(doc(ada, path), make(id)));
      await assertSucceeds(setDoc(doc(ada, path), make(id, { updatedAt: NOW + 1, deletedAt: NOW })));
      await assertSucceeds(getDoc(doc(ada, path)));
      await assertSucceeds(getDocs(query(collection(ada, `users/ada/${kind}`), where('syncedAt', '>', Timestamp.fromMillis(0)))));
      await assertSucceeds(deleteDoc(doc(ada, path)));
    });

    for (const [who, db] of [['다른 사람', () => eve], ['로그인하지 않은 사람', () => guest]]) {
      test(`${kind}: ${who}은 읽지도 쓰지도 지우지도 못한다`, async () => {
        await given(path, make(id));
        await assertFails(getDoc(doc(db(), path)));
        await assertFails(getDocs(collection(db(), `users/ada/${kind}`)));
        await assertFails(setDoc(doc(db(), path), make(id)));
        await assertFails(setDoc(doc(db(), `users/ada/${kind}/new`), make('new')));
        await assertFails(updateDoc(doc(db(), path), { updatedAt: NOW + 1, syncedAt: serverTimestamp() }));
        await assertFails(deleteDoc(doc(db(), path)));
      });
    }

    test(`${kind}: 문서 id 나 서버 시각을 꾸며 쓰지 못한다`, async () => {
      await assertFails(setDoc(doc(ada, path), make('other')));
      await assertFails(setDoc(doc(ada, path), make(id, { syncedAt: Timestamp.fromMillis(NOW) })));
      await assertFails(setDoc(doc(ada, path), make(id, { updatedAt: '어제' })));
    });
  }

  test('글은 앱이 정한 길이까지만 들어간다', async () => {
    const write = (path, data) => setDoc(doc(ada, `users/ada/${path}`), data);
    await assertSucceeds(write('diaries/2026-12-29', diary('2026-12-29', { body: '가'.repeat(5000) })));
    await assertFails(write('diaries/2026-12-29', diary('2026-12-29', { body: '가'.repeat(5001) })));
    await assertSucceeds(write('beads/b1', bead('b1', 'h1', null, { note: '가'.repeat(60) })));
    await assertFails(write('beads/b1', bead('b1', 'h1', null, { note: '가'.repeat(61) })));
    await assertFails(write('goals/2026-12', goal('2026-12', { text: '가'.repeat(61) })));
    await assertFails(write('schedules/s1', schedule('s1', { title: '가'.repeat(61) })));
    await assertFails(write('habits/h1', habit('h1', { title: '가'.repeat(201) })));
  });

  test('나중에 더한 칸이 없는 옛 기록도 올라간다', async () => {
    await assertSucceeds(setDoc(doc(ada, 'users/ada/habits/h1'), { id: 'h1', title: '물', ...synced() }));
    await assertSucceeds(setDoc(doc(ada, 'users/ada/beads/b1'), { id: 'b1', habitId: 'h1', ...synced() }));
    await assertSucceeds(setDoc(doc(ada, 'users/ada/schedules/s1'), { id: 's1', title: '점심', epochDay: 1, ...synced() }));
  });

  test('규칙에 없는 경로는 모두 막힌다', async () => {
    for (const path of ['users/ada', 'users/ada/secrets/x', 'admins/ada', 'anything/x']) {
      await assertFails(getDoc(doc(ada, path)));
      await assertFails(setDoc(doc(ada, path), { id: 'x', ...synced() }));
    }
    await assertFails(getDocs(collection(ada, 'users')));
  });
});

describe('함께 채우는 병', () => {
  test('나 혼자인 병만 내 이름으로 만든다', async () => {
    await assertSucceeds(runTransaction(ada, async (t) => { t.set(doc(ada, 'jars/jar'), jar('jar')); }));
    await assertFails(setDoc(doc(guest, 'jars/a'), jar('a')));
    await assertFails(setDoc(doc(eve, 'jars/b'), jar('b')));
    await assertFails(setDoc(doc(ada, 'jars/c'), jar('c', { ownerUid: 'ben' })));
    await assertFails(setDoc(doc(ada, 'jars/d'), jar('d', { memberUids: ['ada', 'ben'] })));
    await assertFails(setDoc(doc(ada, 'jars/e'), jar('e', { members: { ada: member('Ada', 'WOOD'), ben: member('Ben', 'WHITE') } })));
  });

  test('멤버만 병과 구슬을 읽는다', async () => {
    await givenSharedJar();
    await given('jars/jar/beads/b1', bead('b1', 'jar', 'ada', { note: '비밀' }));
    for (const db of [ada, ben]) {
      const uid = db === ada ? 'ada' : 'ben';
      await assertSucceeds(getDocs(query(collection(db, 'jars'), where('memberUids', 'array-contains', uid))));
      await assertSucceeds(getDocs(collection(db, 'jars/jar/beads')));
    }
    for (const db of [eve, guest]) {
      await assertFails(getDoc(doc(db, 'jars/jar')));
      await assertFails(getDocs(collection(db, 'jars')));
      await assertFails(getDocs(query(collection(db, 'jars'), where('memberUids', 'array-contains', 'ada'))));
      await assertFails(getDoc(doc(db, 'jars/jar/beads/b1')));
      await assertFails(getDocs(collection(db, 'jars/jar/beads')));
    }
  });

  test('멤버는 병 정보를 고치지만 멤버 목록과 주인은 못 바꾼다', async () => {
    await givenSharedJar();
    const edit = (db, more) => setDoc(doc(db, 'jars/jar'), habit('jar', { title: '새 이름', ...more }), { merge: true });
    await assertSucceeds(edit(ada));
    await assertSucceeds(edit(ben, { sealedAtBeads: 100 }));
    await assertFails(edit(eve));
    await assertFails(edit(ben, { ownerUid: 'ben' }));
    await assertFails(edit(ben, { ownerUid: deleteField() }));
    await assertFails(edit(ben, { memberUids: ['ben'] }));
    await assertFails(edit(ben, { memberUids: ['ada', 'ben', 'eve'] }));
    await assertFails(edit(ben, { members: { ada: member('놀림', 'WOOD') } }));
  });

  test('구슬은 내 것만 담고 고친다', async () => {
    await givenSharedJar();
    await given('jars/jar/beads/a1', bead('a1', 'jar', 'ada'));
    const at = (db, id) => doc(db, `jars/jar/beads/${id}`);
    await assertSucceeds(setDoc(at(ben, 'b1'), bead('b1', 'jar', 'ben'), { merge: true }));
    await assertSucceeds(setDoc(at(ben, 'b1'), bead('b1', 'jar', 'ben', { deletedAt: NOW, note: '취소' }), { merge: true }));
    await assertFails(setDoc(at(ben, 'b2'), bead('b2', 'jar', 'ada')));
    await assertFails(setDoc(at(ben, 'b3'), bead('b3', 'other', 'ben')));
    await assertFails(setDoc(at(ben, 'b4'), bead('b4', 'jar', 'ben', { note: '가'.repeat(61) })));
    await assertFails(setDoc(at(ben, 'a1'), bead('a1', 'jar', 'ada', { deletedAt: NOW }), { merge: true }));
    await assertFails(setDoc(at(ben, 'a1'), bead('a1', 'jar', 'ben'), { merge: true }));
    await assertFails(deleteDoc(at(ben, 'a1')));
    await assertFails(deleteDoc(at(ada, 'a1')));
    await assertFails(setDoc(at(eve, 'e1'), bead('e1', 'jar', 'eve')));
    await assertFails(setDoc(at(guest, 'g1'), bead('g1', 'jar', 'ada')));
  });
});

describe('초대와 참여', () => {
  beforeEach(() => given('jars/jar', jar('jar')));

  test('멤버만 제 이름으로 초대하고, 이미 있는 코드를 덮어쓰지 못한다', async () => {
    const create = (db, code, more) => setDoc(doc(db, 'invites', code), invite(more));
    await assertSucceeds(create(ada, 'CODE'));
    await assertFails(create(ada, 'CODE'));
    await assertFails(create(eve, 'EVIL', { createdBy: 'eve' }));
    await assertFails(create(ada, 'FAKE', { createdBy: 'ben' }));
    await assertFails(create(ada, 'USED', { usedBy: 'ben' }));
    await assertFails(create(ada, 'LONG', { expiresAt: Timestamp.fromMillis(Date.now() + 72 * HOUR) }));
    await assertFails(create(ada, 'GONE', { jarId: 'no-such-jar' }));
  });

  test('초대는 코드를 아는 로그인한 사람만 한 건씩 읽는다', async () => {
    await given('invites/CODE', invite());
    await assertSucceeds(getDoc(doc(ben, 'invites/CODE')));
    await assertSucceeds(getDoc(doc(ben, 'invites/NONE')));
    await assertFails(getDoc(doc(guest, 'invites/CODE')));
    await assertFails(getDocs(collection(ben, 'invites')));
    await assertFails(getDocs(query(collection(ben, 'invites'), where('createdBy', '==', 'ada'))));
  });

  test('초대 코드로 참여하면 병을 읽는다', async () => {
    await given('invites/CODE', invite());
    await assertFails(getDoc(doc(ben, 'jars/jar')));
    await assertSucceeds(join(ben, 'ben'));
    await assertSucceeds(getDoc(doc(ben, 'jars/jar')));
  });

  test('한 번 쓴 코드와 지난 코드, 다른 병의 코드로는 참여하지 못한다', async () => {
    await given('invites/USED', invite({ usedBy: 'ben' }));
    await given('invites/LATE', invite({ expiresAt: Timestamp.fromMillis(Date.now() - HOUR) }));
    await given('invites/OTHER', invite({ jarId: 'other' }));
    for (const code of ['USED', 'LATE', 'OTHER', 'NONE']) await assertFails(join(eve, 'eve', code));
  });

  test('코드 없이, 또는 코드를 썼다고 적지 않고는 참여하지 못한다', async () => {
    await given('invites/CODE', invite());
    const add = { memberUids: arrayUnion('eve'), 'members.eve': member('Eve', 'WHITE'), syncedAt: serverTimestamp() };
    await assertFails(updateDoc(doc(eve, 'jars/jar'), add));
    await assertFails(updateDoc(doc(eve, 'jars/jar'), { ...add, joinCode: 'CODE' }));
  });

  test('참여하면서 다른 것을 함께 바꾸지 못한다', async () => {
    await given('invites/CODE', invite());
    await assertFails(join(eve, 'eve', 'CODE', { title: '내 병' }));
    await assertFails(join(eve, 'eve', 'CODE', { ownerUid: 'eve' }));
    await assertFails(join(eve, 'eve', 'CODE', { memberUids: ['eve'] }));
    await assertFails(join(eve, 'eve', 'CODE', { 'members.ada.displayName': '놀림' }));
    await assertFails(join(eve, 'ben'));
  });

  test('두 사람이 차면 유효한 코드로도 못 들어온다', async () => {
    await givenSharedJar();
    await given('invites/CODE', invite());
    await assertFails(join(eve, 'eve'));
  });

  test('초대는 만든 사람만 지우고, 내용은 아무도 고치지 못한다', async () => {
    await given('invites/CODE', invite());
    await assertFails(updateDoc(doc(ada, 'invites/CODE'), { expiresAt: Timestamp.fromMillis(Date.now() + 90 * HOUR) }));
    await assertFails(updateDoc(doc(ben, 'invites/CODE'), { usedBy: 'eve', usedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(ben, 'invites/CODE'), { usedBy: 'ben', jarId: 'other' }));
    await assertFails(deleteDoc(doc(ben, 'invites/CODE')));
    await assertSucceeds(deleteDoc(doc(ada, 'invites/CODE')));
  });
});

describe('떠나기와 계정 삭제', () => {
  beforeEach(async () => {
    await givenSharedJar();
    await given('jars/jar/beads/a1', bead('a1', 'jar', 'ada', { note: '아다의 메모' }));
    await given('jars/jar/beads/b1', bead('b1', 'jar', 'ben', { note: '벤의 메모' }));
  });

  test('떠나면 더는 읽지도 쓰지도 못하고, 남은 사람은 그대로다', async () => {
    await assertSucceeds(leave(ben, 'ben'));
    await assertFails(getDoc(doc(ben, 'jars/jar')));
    await assertFails(getDocs(collection(ben, 'jars/jar/beads')));
    await assertFails(setDoc(doc(ben, 'jars/jar/beads/b2'), bead('b2', 'jar', 'ben')));
    await assertFails(setDoc(doc(ben, 'jars/jar/beads/b1'), bead('b1', 'jar', 'ben'), { merge: true }));
    await assertSucceeds(getDocs(collection(ada, 'jars/jar/beads')));
  });

  test('남을 내보내거나, 떠나면서 병을 바꾸지 못한다', async () => {
    await assertFails(leave(ben, 'ada'));
    await assertFails(leave(eve, 'ben'));
    await assertFails(leave(ben, 'ben', { title: '빈 병' }));
    await assertFails(leave(ben, 'ben', { 'members.ada.displayName': '놀림' }));
    await assertFails(leave(ben, 'ben', { memberUids: [] }));
  });

  test('계정을 지울 때 내 구슬만 주인을 끊는다', async () => {
    const disown = () => ({ ownerUid: 'deleted', note: null, updatedAt: NOW + 1, syncedAt: serverTimestamp() });
    const batch = writeBatch(ben);
    batch.update(doc(ben, 'jars/jar/beads/b1'), disown());
    await assertSucceeds(batch.commit());
    await assertFails(updateDoc(doc(ben, 'jars/jar/beads/a1'), disown()));
    await assertFails(updateDoc(doc(ben, 'jars/jar/beads/b1'), { ...disown(), ownerUid: 'ben' }));
    await assertSucceeds(leave(ben, 'ben', { 'members.ben.accountDeleted': true, 'members.ben.displayName': '' }));
  });

  test('마지막 사람만 병과 구슬을 지운다', async () => {
    await assertFails(deleteDoc(doc(ada, 'jars/jar')));
    await assertSucceeds(leave(ben, 'ben'));
    await assertFails(deleteDoc(doc(ben, 'jars/jar')));
    await assertFails(deleteDoc(doc(ben, 'jars/jar/beads/b1')));
    await assertSucceeds(deleteDoc(doc(ada, 'jars/jar/beads/a1')));
    await assertSucceeds(deleteDoc(doc(ada, 'jars/jar/beads/b1')));
    await assertSucceeds(deleteDoc(doc(ada, 'jars/jar')));
  });
});
