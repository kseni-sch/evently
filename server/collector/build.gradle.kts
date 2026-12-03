plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(project(":catalog-api"))
    implementation(project(":contracts"))
    implementation(libs.spring.boot.jdbc)
    implementation(libs.spring.boot.liquibase)
    implementation(libs.spring.boot.kafka)
    implementation(libs.spring.boot.jackson)
    implementation(libs.kotlin.reflect)
    implementation(libs.jsoup)
    implementation(libs.jackson.kotlin)
    implementation(libs.coroutines)
    runtimeOnly(libs.postgresql)
}

tasks.bootJar {
    archiveFileName.set("collector.jar")
}

tasks.test {
    inputs.property("telegramLiveTest", System.getenv("TELEGRAM_LIVE_TEST") ?: "false")
    inputs.property("groqLiveTest", System.getenv("GROQ_LIVE_TEST") ?: "false")
}
