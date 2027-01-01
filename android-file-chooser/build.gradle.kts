plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.obsez.android.lib.filechooser"
  compileSdk = 36

  defaultConfig {
    minSdk = 24
  }

  buildTypes {
    create("devDebug") {
      initWith(getByName("debug"))
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

dependencies {
  implementation("androidx.appcompat:appcompat:1.7.1")
}
