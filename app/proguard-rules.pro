# R8 규칙. 라이브러리 대부분(Hilt, Room, Lottie, Compose)은 자체 consumer 규칙을 싣고 온다.

# Filament: 네이티브(JNI) 코드가 Java 클래스·메서드를 이름으로 찾는다. 이름이 바뀌면 실행 중 크래시가 난다.
-keep class com.google.android.filament.** { *; }

# 크래시 스택에서 줄 번호를 볼 수 있게 남기고, 파일 이름은 숨긴다
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
