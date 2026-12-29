import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val appVersion: String = providers.gradleProperty("app.version").get()

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.add("kotlin.time.ExperimentalTime")
    }
}

dependencies {
    implementation(projects.shared)
    implementation(compose.desktop.currentOs)
}

compose.desktop {
    application {
        mainClass = "com.adamfoerster.mdcalendar.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg)
            packageName = "MdCalendar"
            packageVersion = appVersion
            description = "Calendar whose events are Markdown files."
            vendor = "Adam Foerster"
            // Never change: it lets a newer installer upgrade the installed app in place.
            macOS {
                bundleID = "com.adamfoerster.mdcalendar"
                iconFile.set(project.file("icons/mdcalendar.icns"))
            }
            windows {
                upgradeUuid = "6c1d4a52-3f0e-4b86-9a57-2d8e1b7c93f4"
                iconFile.set(project.file("icons/mdcalendar.ico"))
                // Installs under %LOCALAPPDATA% for the current user only: no administrator rights needed.
                perUserInstall = true
                shortcut = true
                menu = true
                menuGroup = "MdCalendar"
            }
        }
    }
}

// Windows only: builds the installer (jpackage needs the WiX Toolset 3 on PATH) and copies
// MdCalendar-<version>.msi to desktopApp/build/windows.
tasks.register<Copy>("windowsMsi") {
    group = "distribution"
    description = "Builds the per-user Windows installer (MdCalendar-<version>.msi)."
    dependsOn("packageMsi")
    from(layout.buildDirectory.dir("compose/binaries/main/msi")) { include("*.msi") }
    into(layout.buildDirectory.dir("windows"))
}

// macOS only: builds the disk image and copies MdCalendar-<version>.dmg to desktopApp/build/macos.
tasks.register<Copy>("macosDmg") {
    group = "distribution"
    description = "Builds the macOS installer (MdCalendar-<version>.dmg)."
    dependsOn("packageDmg")
    from(layout.buildDirectory.dir("compose/binaries/main/dmg")) { include("*.dmg") }
    into(layout.buildDirectory.dir("macos"))
}
