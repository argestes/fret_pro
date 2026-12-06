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

// The UI tests open and change songs. Give them a clean home folder, so the
// autosave never writes into the user's own ~/.fretpro/songs.
tasks.named<Test>("desktopTest") {
    val testHome = layout.buildDirectory.dir("test-home").get().asFile
    systemProperty("user.home", testHome.absolutePath)
    doFirst { testHome.deleteRecursively() }
}
