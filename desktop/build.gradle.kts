import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.compose") version "1.10.0"
}

val appVersionName = providers.gradleProperty("radixVersionName").orNull ?: "1.1.0"
val appVersionCode = providers.gradleProperty("radixVersionCode").orNull?.toIntOrNull() ?: 2
// jpackage requires strictly numeric MAJOR.MINOR.PATCH with MAJOR >= 1
val packageVer = appVersionName
    .removePrefix("v")
    .split(".")
    .map { it.filter(Char::isDigit).ifEmpty { "0" } }
    .let { parts ->
        val major = (parts.getOrNull(0)?.toIntOrNull() ?: 1).coerceAtLeast(1)
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        "$major.$minor.$patch"
    }

group = "com.aistudio.eridani"
version = packageVer

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

sourceSets {
    main {
        kotlin {
            // Reuse the exact pure-Kotlin domain engine from the Android app
            srcDir("../app/src/main/java/com/example/domain")
        }
    }
}

val generatedVersionDir = layout.buildDirectory.dir("generated/versionResources")
val generateVersionProperties by tasks.registering {
    outputs.dir(generatedVersionDir)
    inputs.property("versionName", appVersionName)
    inputs.property("versionCode", appVersionCode)
    doLast {
        val dir = generatedVersionDir.get().asFile
        dir.mkdirs()
        dir.resolve("app-version.properties").writeText(
            "versionName=$appVersionName\nversionCode=$appVersionCode\n"
        )
    }
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(generateVersionProperties)
    from(generatedVersionDir)
    from("../app/src/main/res/font") {
        include("*.ttf")
        into("font")
    }
    from("icons/icon.png")
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

compose.desktop {
    application {
        mainClass = "com.example.desktop.MainKt"

        nativeDistributions {
            targetFormats(
                TargetFormat.Msi,
                TargetFormat.Exe,
                TargetFormat.Deb,
                TargetFormat.Dmg
            )
            packageName = "104 Eridani"
            packageVersion = packageVer
            description = "104 Eridani - Base 2-36 Converter with Eridian Numerology"
            vendor = "104 Eridani"
            copyright = "104 Eridani"
            modules("java.prefs", "java.desktop", "jdk.unsupported")

            windows {
                menu = true
                shortcut = true
                perUserInstall = true
                menuGroup = "104 Eridani"
                upgradeUuid = "7e41c6b4-8a29-4f53-91b7-04e104e2d1a0"
                iconFile.set(project.file("icons/icon.ico"))
            }

            linux {
                packageName = "eridani-104"
                debMaintainer = "maintainers@104eridani.local"
                menuGroup = "Utility"
                iconFile.set(project.file("icons/icon.png"))
            }

            macOS {
                bundleID = "com.aistudio.eridani104"
                val macIcon = project.file("icons/icon.icns")
                if (macIcon.exists()) {
                    iconFile.set(macIcon)
                }
            }
        }
    }
}
