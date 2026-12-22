"""달력의 공휴일·기념일 자료(core/data/src/main/res/raw/holidays.csv)를 만든다.

자료는 파이썬 패키지 holidays(MIT)이고, 한국 2027년은 정부가 발표한 월력요항(24일, 대체공휴일 7일)과 같은지 검사한다.
임시공휴일처럼 새로 정해지는 날은 패키지를 올리고 다시 돌린다. 한 줄: 나라,날짜,이름,종류
종류: off 쉬는 날 / sub 대체공휴일 / day 쉬지 않는 기념일
사용: pip install -U holidays && python scripts/calendar/make_holidays.py   (저장소 루트에서)
"""
import datetime
import pathlib

import holidays

OUT = pathlib.Path("core/data/src/main/res/raw/holidays.csv")
YEARS = range(2025, 2037)
KR = {
    "신정연휴": "NEW_YEAR", "설날": "SEOLLAL", "설날 전날": "SEOLLAL_BREAK", "설날 다음날": "SEOLLAL_BREAK", "삼일절": "INDEPENDENCE_MOVEMENT",
    "노동절": "LABOR", "근로자의 날": "LABOR", "근로자의날": "LABOR", "어린이날": "CHILDREN", "부처님오신날": "BUDDHA", "현충일": "MEMORIAL", "제헌절": "CONSTITUTION",
    "광복절": "LIBERATION", "추석": "CHUSEOK", "추석 전날": "CHUSEOK_BREAK", "추석 다음날": "CHUSEOK_BREAK", "개천절": "FOUNDATION",
    "한글날": "HANGEUL", "기독탄신일": "CHRISTMAS", "지방선거일": "ELECTION", "국회의원 선거일": "ELECTION", "대통령 선거일": "ELECTION",
    "임시공휴일": "TEMPORARY",
}
US = {
    "New Year's Day": "NEW_YEAR", "Martin Luther King Jr. Day": "MARTIN_LUTHER_KING", "Washington's Birthday": "PRESIDENTS",
    "Memorial Day": "MEMORIAL", "Juneteenth National Independence Day": "JUNETEENTH", "Independence Day": "INDEPENDENCE",
    "Labor Day": "LABOR", "Columbus Day": "COLUMBUS", "Veterans Day": "VETERANS", "Thanksgiving Day": "THANKSGIVING",
    "Christmas Day": "CHRISTMAS",
}


def rows(country, names, days, substitute):
    for year in YEARS:
        table = holidays.country_holidays(country, years=year, language="ko" if country == "KR" else "en_US")
        for day, joined in sorted(table.items()):
            for name in joined.split("; "):
                base = name.removesuffix(substitute)
                if base not in names:
                    raise SystemExit(f"모르는 이름: {country} {day} {name}")
                yield country, day.isoformat(), names[base], "sub" if base != name else "off"
        for month, date, name in days:
            yield country, datetime.date(year, month, date).isoformat(), name, "day"


lines = [",".join(r) for r in (*rows("KR", KR, ((2, 14, "VALENTINE"), (3, 14, "WHITE_DAY")), " 대체 휴일"),
                               *rows("US", US, ((2, 14, "VALENTINE"),), " (observed)"))]
official = [line for line in lines if line.startswith("KR,2027") and not line.endswith(",day")]
assert len(official) == 24 and sum(line.endswith(",sub") for line in official) == 7, official
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
print(len(lines), "줄, holidays", holidays.__version__)
