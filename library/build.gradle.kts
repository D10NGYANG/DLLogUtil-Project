@file:OptIn(ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    id("maven-publish")
}

group = "com.github.D10NGYANG"
version = "0.3.0"

kotlin {
    withSourcesJar(publish = true)

    jvmToolchain(8)
    androidTarget {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_1_8
        }
        publishLibraryVariants("release")
    }
    jvm()
    js {
        browser {
            testTask { useKarma { useChromeHeadless() } }
        }
        nodejs()
        binaries.library()
    }
    wasmJs {
        nodejs()
        browser {
            testTask { useKarma { useChromeHeadless() } }
        }
        binaries.library()
    }
    wasmWasi {
        nodejs()
        binaries.library()
    }
    linuxX64()
    linuxArm64()
    macosX64()
    macosArm64()
    iosArm64()
    iosSimulatorArm64()
    iosX64()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        commonMain.dependencies {
            // 协程
            api(libs.kotlinx.coroutines)
            implementation(libs.kotlinx.atomicfu)
        }
    }
}

android {
    namespace = "com.d10ng.log"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

publishing {
    repositories {
        maven {
            name = "local"
            url = uri(providers.gradleProperty("localMavenRepository")
                .getOrElse("/Users/d10ng/project/kotlin/maven-repo/repository"))
        }
    }
}
