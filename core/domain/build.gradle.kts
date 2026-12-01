plugins {
    alias(libs.plugins.habittracker.jvm.library)
}

dependencies {
    // 도메인 API가 Habit, BeadDrop 같은 모델 타입을 그대로 노출하므로 api로 전달한다
    api(projects.core.model)
}
