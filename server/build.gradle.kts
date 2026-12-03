import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.ktlint)
}

allprojects {
    group = "ru.schigreva"
    version = "0.0.1-SNAPSHOT"

    repositories {
        mavenCentral()
    }
}

val libraries = libs

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")

    extensions.configure<KotlinJvmProjectExtension> {
        jvmToolchain(
            libraries.versions.java
                .get()
                .toInt(),
        )
    }

    dependencies {
        "implementation"(platform(libraries.spring.boot.bom))
        "testImplementation"(libraries.spring.boot.test)
        "testRuntimeOnly"(libraries.junit.launcher)
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }
}
