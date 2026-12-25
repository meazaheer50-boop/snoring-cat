plugins {
    kotlin("multiplatform") version "2.4.21"
    kotlin("plugin.compose") version "2.4.21"
    id("org.jetbrains.compose") version "1.13.0"
}

// The screens, duas and settings are the Android app's own files, copied in at build time. Only the
// Android-only parts are left out; this project has iPhone versions of them with the same names.
val sharedCode by tasks.registering(Sync::class) {
    from("../dua-tracker/app/src/main/java")
    into(layout.buildDirectory.dir("shared"))
    exclude(
        "**/MainActivity.kt",
        "**/platform/**",
        "**/reminders/**",
        "**/playback/PlayerHub.kt",
        "**/playback/PlaybackService.kt",
    )
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "DuaKit"
            isStatic = true
        }
    }
    sourceSets {
        iosMain {
            kotlin.srcDir(sharedCode)
            dependencies {
                implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
                implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
                implementation("org.jetbrains.compose.ui:ui:1.13.0")
                implementation("org.jetbrains.compose.ui:ui-backhandler:1.13.0")
                implementation("org.jetbrains.compose.material3:material3:1.13.0")
                implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
                implementation("androidx.datastore:datastore-preferences-core:1.2.1")
            }
        }
        all { languageSettings.optIn("kotlinx.cinterop.ExperimentalForeignApi") }
    }
}
