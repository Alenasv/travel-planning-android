import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt.android)
    kotlin("kapt")
}

val apiBaseUrl = providers.environmentVariable("TRAVEL_API_BASE_URL")
    .orElse(providers.gradleProperty("TRAVEL_API_BASE_URL"))
    .get().trim().let { if (it.endsWith("/")) it else "$it/" }
val apiUri = URI(apiBaseUrl)
require(apiUri.scheme in listOf("http", "https") && !apiUri.host.isNullOrBlank()
        && apiUri.rawQuery == null && apiUri.rawFragment == null && apiUri.userInfo == null) {
    "TRAVEL_API_BASE_URL must be an HTTP(S) URL without credentials, query or fragment"
}

android {
    namespace = "com.example.travel_planning"
    compileSdk = 36

    defaultConfig {
        val uploadPlaceRemoved = providers.environmentVariable("TRAVEL_UPLOAD_PLACE_REMOVED")
            .orElse(providers.gradleProperty("TRAVEL_UPLOAD_PLACE_REMOVED"))
            .orElse("false").get().toBooleanStrict()
        buildConfigField("boolean", "UPLOAD_PLACE_REMOVED", uploadPlaceRemoved.toString())
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        applicationId = "com.example.travel_planning"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }


    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}
kapt {
    correctErrorTypes = true
}

tasks.matching { it.name == "prepareKotlinIdeaImport" }.configureEach {
    dependsOn("generateDebugAndroidTestBuildConfig")
}

dependencies {
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.gson)
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation("androidx.work:work-runtime-ktx:2.10.2")
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose.android)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.coil)
    implementation(libs.logging.interceptor)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    kapt(libs.androidx.room.compiler)
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
