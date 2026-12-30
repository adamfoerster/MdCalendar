plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

val appVersionName: String = providers.gradleProperty("app.version").get()

/** 0.1.0 becomes 100, 1.2.3 becomes 10203 — monotonic without a second thing to bump. */
val appVersionCode: Int = appVersionName.split(".").let { (major, minor, patch) ->
    major.toInt() * 10_000 + minor.toInt() * 100 + patch.toInt()
}

/** Compose Multiplatform has no BuildConfig in common code: `app.version` is written into one generated file. */
val generateAppVersion = tasks.register("generateAppVersion") {
    val outputDir = layout.buildDirectory.dir("generated/version/kotlin")
    val name = appVersionName
    val code = appVersionCode

    inputs.property("name", name)
    inputs.property("code", code)
    outputs.dir(outputDir)

    doLast {
        val file = outputDir.get().asFile.resolve("com/adamfoerster/mdcalendar/AppVersion.kt")
        file.parentFile.mkdirs()
        file.writeText(
            """
            package com.adamfoerster.mdcalendar

            /** Generated from `app.version` in gradle.properties. Do not edit. */
            object AppVersion {
                const val NAME: String = "$name"
                const val CODE: Int = $code
            }

            """.trimIndent(),
        )
    }
}

kotlin {
    compilerOptions { optIn.add("kotlin.time.ExperimentalTime") }

    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateAppVersion)
        }
        commonMain.dependencies {
            api(libs.kotlinxDatetime)
            implementation(libs.kotlinxCoroutinesCore)
            implementation(libs.kotlinxSerializationJson)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
        // Plain java.io code that Android and desktop share.
        val desktopMain by getting {
            kotlin.srcDir("src/jvmShared/kotlin")
            dependencies {
                implementation(libs.kotlinxCoroutinesSwing)
            }
        }
        val androidMain by getting {
            kotlin.srcDir("src/jvmShared/kotlin")
            dependencies {
                implementation("androidx.documentfile:documentfile:1.0.1")
                implementation("androidx.core:core-ktx:1.13.1")
                implementation(libs.androidx.activityCompose)
                implementation(libs.kotlinxCoroutinesAndroid)
                implementation(project.dependencies.platform(libs.koin.bom))
                implementation(libs.koin.android)
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinxCoroutinesTest)
        }
    }
}

android {
    namespace = "com.adamfoerster.mdcalendar.shared"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.resources {
    packageOfResClass = "com.adamfoerster.mdcalendar.resources"
}

/** `desktopTest` renders the shell offscreen to PNGs; `-PscreensDir=<dir>` redirects the output. */
tasks.named<Test>("desktopTest") {
    val screensDir = providers.gradleProperty("screensDir")
        .orElse(layout.buildDirectory.dir("screens").map { it.asFile.path })
    systemProperty("mdcalendar.screens.dir", screensDir.get())
}
