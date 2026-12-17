dependencies {
    implementation(project(":users"))
    implementation(project(":catalog-api"))
    implementation(libs.spring.context)
    implementation(libs.slf4j)
    implementation(libs.jackson.kotlin)
}
