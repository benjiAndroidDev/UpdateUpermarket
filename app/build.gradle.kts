plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.benjamin.upermarket"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.benjamin.upermarket"
        minSdk = 26
        targetSdk = 35 
        versionCode = 9
        versionName = "1.8"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        buildConfigField("String", "MAPS_API_KEY", "\"AIzaSyD1wT18QTiCkIWfGOoitiLSYSm93K7SRHk\"")
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile("src/com.upermarket.app/AndroidManifest.xml")
            java.setSrcDirs(listOf("src/com.upermarket.app/java"))
            res.setSrcDirs(listOf("src/com.upermarket.app/res"))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // MAPBOX SDKS (Harmonized to NDK27 - 11.21.0 to match Navigation 3.21.0)
    implementation("com.mapbox.maps:android-ndk27:11.21.0")
    implementation("com.mapbox.extension:maps-compose-ndk27:11.21.0")
    
    // Search SDK with exclusion to prevent common library conflict
    implementation("com.mapbox.search:mapbox-search-android:2.1.0") {
        exclude(group = "com.mapbox.common", module = "common")
    }
    
    // Full Navigation Suite (NDK27)
    implementation("com.mapbox.navigationcore:android-ndk27:3.21.0")
    implementation("com.mapbox.navigationcore:ui-maps-ndk27:3.21.0")
    implementation("com.mapbox.navigationcore:voice-ndk27:3.21.0")
    implementation("com.mapbox.navigationcore:tripdata-ndk27:3.21.0")
    implementation("com.mapbox.navigationcore:ui-components-ndk27:3.21.0")
    implementation("com.mapbox.navigationcore:copilot-ndk27:3.21.0")
    implementation(libs.androidx.compose.foundation.foundation)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    
    // UI - XML Support
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.ui)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // Serialization & Networking
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Google Sign-In & Credentials
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    // CameraX & ML Kit
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.barcode.scanning)
    implementation(libs.play.services.mlkit.barcode.scanning)
    implementation(libs.guava)
    implementation("com.google.guava:listenablefuture:1.0")

    // GOOGLE MAPS
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:6.4.1")
    implementation("com.google.android.gms:play-services-location:21.3.0")

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation("com.google.code.gson:gson:2.10.1")
    implementation(libs.androidx.datastore.preferences)
    
    implementation(libs.androidx.compose.material.icons.extended)
    
    // FIREBASE
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
}
