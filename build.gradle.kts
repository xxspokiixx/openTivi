// Top-level build file: plugin versions are declared once in gradle/libs.versions.toml.
// AGP 9 enables built-in Kotlin (no kotlin-android plugin); the kotlin-compose plugin
// declaration here aligns the Kotlin Gradle plugin to its version (2.4.21).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
