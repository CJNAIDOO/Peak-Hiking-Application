import java.util.Properties
import java.io.FileInputStream

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(FileInputStream(localPropertiesFile))
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.peak_poe_pt2"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "za.peakhiking.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] = localProperties.getProperty("MAPS_API_KEY") ?: ""

        // Part 3: the app talks to the PEAK API hosted on Render. To test against a local API
        // instead, add API_BASE_URL=http://127.0.0.1:4000/ to local.properties (with adb reverse).
        val apiBaseUrl = localProperties.getProperty("API_BASE_URL") ?: "https://peak-api-z8rg.onrender.com/"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildTypes {
        debug {
            // Plain HTTP is only allowed in debug builds, for testing against a local API
            manifestPlaceholders["usesCleartextTraffic"] = "true"
        }
        release {
            // The released app only ever uses the hosted API over HTTPS
            manifestPlaceholders["usesCleartextTraffic"] = "false"
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures{

        viewBinding = true
        buildConfig = true
    }

    // Part 3: lets Robolectric UI tests load the app's real layouts, strings and themes
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)

    // Part 3: front-end (UI) tests. Robolectric runs real screens on the JVM, so they run in
    // CI's existing testDebugUnitTest step without an emulator.
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit-ktx:1.2.1")
    testImplementation("androidx.fragment:fragment-testing:1.8.5")
    testImplementation("androidx.navigation:navigation-testing:2.8.4")
    debugImplementation("androidx.fragment:fragment-testing-manifest:1.8.5")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    //Retrofit dependencies
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    //logging-interceptor dependency
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    //Material component dependency
    implementation("com.google.android.material:material:1.12.0")

    //Firebase auth
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-auth")
    //Firebase Cloud Messaging: push notifications from the PEAK API (Part 3)
    implementation("com.google.firebase:firebase-messaging")

    //Credential Manager (Google Sign-In)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    ///Navigation
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.4")
    implementation("androidx.navigation:navigation-ui-ktx:2.8.4")

    //ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")

    //Needed for async api calls
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    //Needed for RecylcerViews
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    //needed to load images asyncronously over the internet
    implementation("com.github.bumptech.glide:glide:4.16.0")

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    implementation(libs.androidx.cardview)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    //Biometric authentication (BiometricPrompt)
    implementation(libs.androidx.biometric)

    //WorkManager: background upload of hikes recorded offline (Part 3)
    implementation(libs.androidx.work.runtime.ktx)

    implementation("com.google.android.gms:play-services-location:21.3.0")

    //Launch screen that matches the app's light/dark theme (Part 3 UI)
    implementation("androidx.core:core-splashscreen:1.0.1")
}