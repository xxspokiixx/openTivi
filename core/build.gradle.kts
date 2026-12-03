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

    testOptions {
        unitTests {
            // Let Robolectric see test assets (Room schemas for MigrationTestHelper).
            isIncludeAndroidResources = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

ksp {
    // Schemas live on the unit-test asset path so MigrationTestHelper reads them.
    arg("room.schemaLocation", "$projectDir/src/test/assets/schemas")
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
    // mpv replaces libVLC: shipping both AARs collides on libc++_shared.so.
    implementation("app.gyrolet.mpvlib:mpvlib:${libs.versions.mpvlib.get()}@aar")
    api(libs.work.runtime)
    api(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kxml2)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room.testing)
}
