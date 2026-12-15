plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinJvm) apply false
}

/**
 * The version, the changelog and the in-app release notes are three halves of one statement, and
 * they drift apart the moment nothing checks them. This is that check. Everything the action needs
 * is read into a local first so nothing reaches back into the build script.
 */
val verifyVersion = tasks.register("verifyVersion") {
    group = "verification"
    description = "Checks that CHANGELOG.md and the in-app release notes match app.version."

    val declared = providers.gradleProperty("app.version")
    val changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG.md")).asText
    val notes = providers.fileContents(
        layout.projectDirectory.file(
            "shared/src/commonMain/kotlin/com/adamfoerster/mdcalendar/core/releasenotes/ReleaseNotes.kt",
        ),
    ).asText

    doLast {
        val version = declared.orNull ?: error("app.version is missing from gradle.properties.")
        val text = changelog.orNull ?: error("CHANGELOG.md is missing from the project root.")
        val notesText = notes.orNull ?: error("ReleaseNotes.kt is missing.")

        val newest = Regex("""^## \[(\d+\.\d+\.\d+)]""", RegexOption.MULTILINE)
            .find(text)?.groupValues?.get(1)
            ?: error("CHANGELOG.md has no version heading like \"## [0.1.0] - 2026-09-01\".")
        check(newest == version) {
            "app.version is $version but CHANGELOG.md's newest entry is $newest.\n" +
                "A feature is not finished until both say the same thing."
        }

        val newestNote = Regex("""version = "(\d+\.\d+\.\d+)"""").find(notesText)?.groupValues?.get(1)
            ?: error("ReleaseNotes.kt has no entry.")
        check(newestNote == version) {
            "app.version is $version but the newest in-app release note is $newestNote."
        }
    }
}

/** The upload key must never enter the repo. Checks file names and the build file's shape; never reads a value. */
val verifySigning = tasks.register("verifySigning") {
    group = "verification"
    description = "Checks that no signing key or secret is in the repo and the build reads mdcalendar.*."

    val keyFiles = fileTree(layout.projectDirectory) {
        include("**/*.jks", "**/*.keystore", "**/*.p12", "**/*.pfx")
        exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**", "**/.git/**", "**/.idea/**")
    }
    val rootProps = providers.fileContents(layout.projectDirectory.file("gradle.properties")).asText
    val buildFile = providers.fileContents(layout.projectDirectory.file("androidApp/build.gradle.kts")).asText

    doLast {
        val found = keyFiles.files.map { it.name }
        check(found.isEmpty()) { "Signing key file(s) in the project: $found. Keep keys outside the repo." }

        check(!Regex("""^\s*mdcalendar\.(keystore|key)""", RegexOption.MULTILINE).containsMatchIn(rootProps.orNull ?: "")) {
            "gradle.properties defines an mdcalendar.keystore*/mdcalendar.key.* property. Put it in ~/.gradle/gradle.properties."
        }

        val build = buildFile.orNull ?: error("androidApp/build.gradle.kts is missing.")
        check(!Regex("""(storePassword|keyPassword|keyAlias)\s*=\s*"""").containsMatchIn(build)) {
            "androidApp/build.gradle.kts assigns a literal signing secret."
        }
        listOf(
            "mdcalendar.keystore", "mdcalendar.keystore.password",
            "mdcalendar.key.alias", "mdcalendar.key.password",
        ).forEach {
            check(build.contains("providers.gradleProperty(\"$it\")")) {
                "androidApp/build.gradle.kts does not read providers.gradleProperty(\"$it\")."
            }
        }
        check(build.contains("signingConfig = signingConfigs.findByName(\"release\")")) {
            "The release build type must set signingConfig = signingConfigs.findByName(\"release\")."
        }
    }
}

tasks.register("verify") {
    group = "verification"
    description = "The gate a change has to pass: tests green, version/changelog/release notes agree, signing hygiene, app compiles."
    dependsOn(verifyVersion, verifySigning, ":shared:testDebugUnitTest", ":shared:desktopTest", ":androidApp:assembleDebug", ":desktopApp:compileKotlin")
}
