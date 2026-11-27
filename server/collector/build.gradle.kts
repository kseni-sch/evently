dependencies {
    implementation(project(":events"))
    implementation(libs.spring.context)
    implementation(libs.spring.jdbc)
    implementation(libs.slf4j)
    implementation(libs.jsoup)
    implementation(libs.jackson.kotlin)
}

tasks.test {
    inputs.property("telegramLiveTest", System.getenv("TELEGRAM_LIVE_TEST") ?: "false")
    inputs.property("groqLiveTest", System.getenv("GROQ_LIVE_TEST") ?: "false")
}
