plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.greatest.player.core"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    api(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.xz)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.activity.ktx)

    api(libs.media3.exoplayer)
    api(libs.media3.ui)
    implementation(libs.media3.effect)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.libvlc)
    api(libs.work.runtime)
    api(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kxml2)
    testImplementation(libs.mockwebserver)
}
