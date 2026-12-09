# 폰트

| 파일 | 원본 | 처리 | 쓰임 |
|---|---|---|---|
| `res/font/maruburi_semibold.ttf` | 마루부리 SemiBold (github.com/fonts-archive/MaruBuri, 네이버 나눔 글꼴) | 영문·KS X 1001 완성형 한글 2,350자·기호만 남김 (3.2MB → 1.3MB) | 제목·화면 이름·습관 이름 |
| `res/font/pretendard_{regular,medium,semibold}.otf` | Pretendard (github.com/orioncactus/pretendard) | 같은 글자만 남기고 `tnum` 유지 (각 1.5MB → 0.33MB) | 화면 글·숫자·짧은 안내 |
| `res/font/fraunces_light.ttf` | Fraunces (google/fonts, ofl/fraunces, 가변 글꼴) | wght 300, opsz 72 고정, ASCII만 남김 | 담은 수 같은 큰 숫자 |

다시 만들기: `python3 scripts/fonts/subset_fonts.py <원본 폴더>`.
라이선스: SIL Open Font License 1.1 (`FONTS-OFL.txt`). 2,350자에 없는 한글(예: 똠, 햏)은 시스템 글꼴로 대체되어 보인다.
