plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.qrattendanceapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.qrattendanceapp"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Optional isolated app/storage for management instrumentation tests.
            if (providers.gradleProperty("task8Qa").orNull == "true") {
                applicationIdSuffix = ".task8qa"
                versionNameSuffix = "-task8qa"
            }
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    // Thư viện ZXing hỗ trợ tạo và quét mã QR
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("org.bouncycastle:bcprov-jdk15to18:1.87")
}