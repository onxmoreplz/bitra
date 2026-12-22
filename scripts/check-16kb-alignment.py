#!/usr/bin/env python3
"""출시용 APK 의 네이티브 라이브러리(.so)가 16KB 메모리 페이지 기기를 지원하는지 검사한다.

Google Play 는 Android 15 이상을 대상으로 하는 앱이 64비트 기기에서 16KB 페이지를 지원하도록 요구한다.
AndroidX·Firebase 가 네이티브 라이브러리(.so)를 싣고 오므로, 라이브러리 버전을 올리거나 바꿀 때마다 CI 에서 확인한다.

검사 두 가지 (64비트 ABI 인 arm64-v8a, x86_64 만):
  1. ELF: 모든 PT_LOAD 구간의 p_align 이 16384 의 배수여야 한다.
  2. ZIP: 압축하지 않고 넣은 .so 의 데이터 시작 위치가 16384 의 배수여야 한다 (AGP 가 맞춰 준다).

사용법: scripts/check-16kb-alignment.py <apk 경로>   (하나라도 어긋나면 종료 코드 1)
"""
import struct
import sys
import zipfile

PAGE = 16384
ABIS = ("lib/arm64-v8a/", "lib/x86_64/")
PT_LOAD = 1


def elf_load_aligns(data: bytes) -> list[int]:
    if data[:4] != b"\x7fELF" or data[4] != 2:  # 64비트 ELF 만
        return []
    endian = "<" if data[5] == 1 else ">"
    e_phoff = struct.unpack_from(endian + "Q", data, 0x20)[0]
    e_phentsize, e_phnum = struct.unpack_from(endian + "HH", data, 0x36)
    aligns = []
    for i in range(e_phnum):
        off = e_phoff + i * e_phentsize
        p_type = struct.unpack_from(endian + "I", data, off)[0]
        if p_type == PT_LOAD:
            aligns.append(struct.unpack_from(endian + "Q", data, off + 0x30)[0])
    return aligns


def main(path: str) -> int:
    bad: list[str] = []
    checked = 0
    with zipfile.ZipFile(path) as apk, open(path, "rb") as raw:
        for info in apk.infolist():
            if not info.filename.endswith(".so") or not info.filename.startswith(ABIS):
                continue
            checked += 1
            aligns = elf_load_aligns(apk.read(info))
            if not aligns or any(a % PAGE for a in aligns):
                bad.append(f"ELF  {info.filename}: PT_LOAD p_align={[hex(a) for a in aligns]}")
            if info.compress_type == zipfile.ZIP_STORED:
                raw.seek(info.header_offset + 26)
                name_len, extra_len = struct.unpack("<HH", raw.read(4))
                start = info.header_offset + 30 + name_len + extra_len
                if start % PAGE:
                    bad.append(f"ZIP  {info.filename}: 데이터 시작 {start} 이 16KB 배수가 아니다")
    print(f"64비트 .so {checked}개 검사")
    for line in bad:
        print("어긋남 -", line)
    if checked == 0:
        print("검사할 .so 가 없다 (경로나 ABI 필터를 확인)")
        return 1
    return 1 if bad else 0


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    sys.exit(main(sys.argv[1]))
