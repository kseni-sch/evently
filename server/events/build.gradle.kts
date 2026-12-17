plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(project(":catalog-api"))
    implementation(project(":contracts"))
    implementation(libs.spring.boot.data.jpa)
    implementation(libs.spring.boot.liquibase)
    implementation(libs.spring.boot.grpc.server)
    implementation(libs.spring.boot.kafka)
    implementation(libs.kotlin.reflect)
    runtimeOnly(libs.postgresql)
}

tasks.bootJar {
    archiveFileName.set("events.jar")
}
