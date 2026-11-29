plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val vcpkgRoot = (findProperty("vcpkg.root") as String?)
    ?: System.getenv("VCPKG_ROOT")
    ?: System.getenv("VCPKG_INSTALLATION_ROOT")
val vcpkgTriplet = (findProperty("vcpkg.triplet") as String?) ?: "arm64-android"
val ndkHome = System.getenv("ANDROID_NDK_HOME") ?: System.getenv("ANDROID_NDK_ROOT")

android {
    namespace = "com.izone.vpn"
    compileSdk = 36
    ndkVersion = "30.0.16248370"

    defaultConfig {
        applicationId = "com.izone.vpn"
        minSdk = 29
        targetSdk = 35
        versionCode = 5
        versionName = "1.4"
        ndk {
            abiFilters += when (vcpkgTriplet) {
                "arm64-android" -> listOf("arm64-v8a")
                "x64-android" -> listOf("x86_64")
                "arm-neon-android" -> listOf("armeabi-v7a")
                else -> listOf("arm64-v8a")
            }
        }
        externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_STL=none")
                if (vcpkgRoot != null) {
                    val ndk = ndkHome ?: throw GradleException(
                        "ANDROID_NDK_HOME is required to build the SoftEther native engine."
                    )
                    val ndkPath = ndk.replace('\\', '/')
                    val vcpkgPath = vcpkgRoot.replace('\\', '/')
                    arguments += listOf(
                        "-DCMAKE_TOOLCHAIN_FILE=$vcpkgPath/scripts/buildsystems/vcpkg.cmake",
                        "-DVCPKG_TARGET_TRIPLET=$vcpkgTriplet",
                        "-DVCPKG_MANIFEST_DIR=${rootProject.projectDir.resolve("third_party/SoftEtherVPN").absolutePath}",
                        "-DVCPKG_CHAINLOAD_TOOLCHAIN_FILE=$ndkPath/build/cmake/android.toolchain.cmake",
                        "-DANDROID_NDK=$ndkPath",
                        "-DCMAKE_ANDROID_NDK=$ndkPath"
                    )
                }
            }
        }
    }

    sourceSets.getByName("main") {
        java.srcDir("../third_party/SoftEtherVPN/SoftEtherVPN-Android/app/src/main/java")
        java.exclude(
            "org/softether/android/AppViewModel.kt",
            "org/softether/android/Dialogs.kt",
            "org/softether/android/MainActivity.kt",
            "org/softether/android/SeTileService.kt",
            "org/softether/android/Settings.kt",
            "org/softether/android/VpnWidgetProvider.kt",
            "org/softether/android/VpnNotifier.kt",
            "**/VpnWidgetProvider.kt",
            "**/SeTileService.kt",
            "**/Settings.kt",
            "**/Dialogs.kt",
            "**/AppViewModel.kt"
        )
        assets.srcDir("../third_party/SoftEtherVPN/SoftEtherVPN-Android/app/src/main/assets")
    }

    buildFeatures { compose = true }
    externalNativeBuild {
        cmake {
            path = file("../third_party/SoftEtherVPN/SoftEtherVPN-Android/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
}


kotlin.sourceSets.getByName("main").kotlin.exclude(
    "**/AppViewModel.kt",
    "**/Dialogs.kt",
    "**/MainActivity.kt",
    "**/SeTileService.kt",
    "**/Settings.kt",
    "**/VpnWidgetProvider.kt",
    "**/VpnNotifier.kt"
)

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("com.wireguard.android:tunnel:1.0.20260102")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.3")
}
