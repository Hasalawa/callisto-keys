plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.callisto.keys.keyboard.service"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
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
    implementation(project(":core:common"))
    implementation(project(":core:ai"))
    implementation(project(":core:clipboard"))
    implementation(project(":core:media"))
    implementation(project(":core:personalization"))
    implementation(project(":core:voice"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:language"))
    implementation(project(":domain"))
    implementation(project(":keyboard:engine"))
    implementation(project(":keyboard:presentation"))
    implementation(project(":keyboard:swipe"))
    implementation(project(":keyboard:theme"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
