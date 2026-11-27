plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(project(":events"))
    implementation(project(":collector"))
    implementation(project(":users"))
    implementation(project(":favorites"))
    implementation(project(":recommendations"))

    implementation(libs.spring.boot.webmvc)
    implementation(libs.springdoc)
    implementation(libs.spring.boot.oauth2.resource.server)
    implementation(libs.spring.boot.jdbc)
    implementation(libs.spring.boot.actuator)
    implementation(libs.spring.boot.validation)
    implementation(libs.kotlin.reflect)
    implementation(libs.jackson.kotlin)
    implementation(libs.spring.boot.liquibase)
    runtimeOnly(libs.postgresql)
    testImplementation(libs.spring.boot.webmvc.test)
    testImplementation(libs.spring.boot.security.test)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
}

tasks.bootJar {
    archiveFileName.set("evently.jar")
}
