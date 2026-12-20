import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

group = "app.querr.lumix"
version = "2.0.0"

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.zxing.core)
    implementation(libs.zxing.javase)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

compose.desktop {
    application {
        mainClass = "app.querr.lumix.desktop.MainKt"

        jvmArgs(
            "-Dawt.useSystemAAFontSettings=on",
            "-Dswing.aatext=true",
            "-Dlumix.version=$version",
        )

        nativeDistributions {
            val hostOs = System.getProperty("os.name").orEmpty().lowercase()
            when {
                hostOs.contains("mac") || hostOs.contains("darwin") -> targetFormats(TargetFormat.Dmg)
                hostOs.contains("linux") -> targetFormats(TargetFormat.AppImage, TargetFormat.Deb)
                else -> targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            }
            packageName = "Lumix"
            packageVersion = "2.0.0"
            description = "Lumix VPN Client for Windows, Linux & macOS"
            vendor = "Querr"
            copyright = "© 2026 Querr"

            appResourcesRootDir.set(project.layout.projectDirectory.dir("resources"))

            modules(
                "java.instrument",
                "java.logging",
                "java.naming",
                "java.net.http",
                "java.sql",
                "jdk.unsupported",
                "jdk.crypto.ec",
            )

            windows {
                iconFile.set(project.file("src/main/resources/lumix.ico"))
                menuGroup = "Querr\\Lumix"
                shortcut = true
            }

            linux {
                iconFile.set(project.file("src/main/resources/lumix.png"))
                packageName = "lumix"
                menuGroup = "Network"
                appCategory = "Network"
                shortcut = true
                rpmLicenseType = "GPL-3.0-only"
                debMaintainer = "querr-dev"
            }

            macOS {
                bundleID = "app.querr.lumix"
                packageName = "Lumix"
                dockName = "Lumix"
                iconFile.set(project.file("src/main/resources/lumix.icns"))
                entitlementsFile.set(project.file("macos-entitlements.plist"))
                appCategory = "public.app-category.utilities"
                infoPlist {
                    extraKeysRawXml = """
                        <key>LSMinimumSystemVersion</key>
                        <string>12.0</string>
                        <key>NSHighResolutionCapable</key>
                        <true/>
                        <key>NSLocalNetworkUsageDescription</key>
                        <string>Lumix использует локальную сеть для безопасной передачи подписок «По воздуху» между вашими устройствами.</string>
                        <key>NSBonjourServices</key>
                        <array>
                            <string>_lumix-share._tcp</string>
                        </array>
                        <key>CFBundleURLTypes</key>
                        <array>
                            <dict>
                                <key>CFBundleTypeRole</key>
                                <string>Editor</string>
                                <key>CFBundleURLName</key>
                                <string>app.querr.lumix.url</string>
                                <key>CFBundleURLSchemes</key>
                                <array>
                                    <string>lumix</string>
                                </array>
                            </dict>
                        </array>
                    """.trimIndent()
                }
            }
        }
    }
}
