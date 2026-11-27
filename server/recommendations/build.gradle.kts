dependencies {
    implementation(project(":users"))
    implementation(project(":events"))
    implementation(libs.spring.context)
    implementation(libs.slf4j)
    implementation(libs.jackson.kotlin)
}
