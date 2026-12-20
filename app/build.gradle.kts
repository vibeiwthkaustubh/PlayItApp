plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.playit"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.playit"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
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

    dependencies {
        implementation(libs.activity.ktx)
        implementation(libs.appcompat)
        implementation(libs.constraintlayout)
        implementation(libs.material)
        testImplementation(libs.junit)
        androidTestImplementation(libs.espresso.core)
        androidTestImplementation(libs.ext.junit)

        // Video streaming & HTTP range playback
        implementation("androidx.media3:media3-exoplayer:1.11.1")
        implementation("androidx.media3:media3-ui:1.11.1")

        // Calling your Spring Boot API & parsing JSON
        implementation("com.squareup.retrofit2:retrofit:3.0.0")
        implementation("com.squareup.retrofit2:converter-gson:3.0.0")

        // Stateless Google Login (Credential Manager)
        implementation("androidx.credentials:credentials:1.6.0")
        implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
        implementation("com.google.android.libraries.identity.googleid:googleid:1.2.1")

        // On-Demand Movie Playlist
        implementation("androidx.recyclerview:recyclerview:1.4.0")
        // Load Google profile picture cleanly
        implementation("com.github.bumptech.glide:glide:5.0.10")
    }
}