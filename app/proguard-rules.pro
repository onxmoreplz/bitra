# R8 규칙. 라이브러리 대부분(Hilt, Room, Compose)은 자체 consumer 규칙을 싣고 온다.

# 크래시 스택에서 줄 번호를 볼 수 있게 남기고, 파일 이름은 숨긴다
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
