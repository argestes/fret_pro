import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    kotlin("multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    jvm("desktop")
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "fret-pro.js"
            }
        }
        binaries.executable()
    }
    jvmToolchain(17)

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(compose.desktop.uiTestJUnit4)
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.fretpro.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg)
            packageName = "Fret Pro"
            packageVersion = "1.0.0"
            description = "Explore guitar scales across the fretboard."
            vendor = "Fret Pro"

            macOS {
                bundleID = "com.fretpro.app"
            }
        }
    }
}

// The UI tests open and change songs. Give them their own home folder, so the
// song autosave never writes into the user's ~/.fretpro/songs. This does not cover
// java.util.prefs (voicing preferences, printer address): on macOS it ignores user.home.
// UI tests must pass a fake VoicingPreferences.
tasks.named<Test>("desktopTest") {
    val testHome = layout.buildDirectory.dir("test-home")
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-Duser.home=${testHome.get().asFile.absolutePath}")
    })
    // Delete only the saved songs. Skiko keeps its native library in test-home/.skiko.
    doFirst { testHome.get().asFile.resolve(".fretpro").deleteRecursively() }
}
