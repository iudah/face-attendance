import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.android")
  id("org.jetbrains.kotlin.plugin.compose")
  id("com.google.gms.google-services")
}

android {
  namespace = "io.github.iudah.face_rec_attendance"
  compileSdk = 35

  defaultConfig {
    applicationId = "io.github.iudah.face_rec_attendance"
    minSdk = 24
    targetSdk = 34
    versionCode = 1
    versionName = "1.0"
    buildConfigField("Boolean", "TEST_ONE_FACE", "false")
    buildConfigField("Boolean", "TEST_GPS_ORIGIN", "false")
    buildConfigField("Boolean", "SKIP_FACE_REG", "false")
    buildConfigField("Boolean", "SKIP_RSSI_MATCHING", "true")
    buildConfigField("Boolean", "BYPASS_LOCATION_REQUIREMENT", "true")
  }

  buildTypes {
    debug {
      buildConfigField("Boolean", "TEST_ONE_FACE", "false")
      buildConfigField("Boolean", "TEST_GPS_ORIGIN", "false")
      buildConfigField("Boolean", "USE_FIREBASE_EMULATOR", "false")
    }
    release {
      buildConfigField("Boolean", "TEST_ONE_FACE", "false")
      buildConfigField("Boolean", "TEST_GPS_ORIGIN", "false")
      buildConfigField("Boolean", "USE_FIREBASE_EMULATOR", "false")
      isMinifyEnabled = true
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

  flavorDimensions += "version"
  productFlavors {
    create("facerecognition") {
      dimension = "version"
      applicationId = "io.github.iudah.face_rec_attendance"
      versionNameSuffix = "-facerecognition"
    }
    create("threefa") {
      dimension = "version"
      applicationId = "io.github.iudah.three_factor_attendance"
      versionNameSuffix = "-threefa"
    }
  }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
  implementation(platform("androidx.compose:compose-bom:2026.06.00"))
  implementation("androidx.compose.ui:ui")
  implementation("androidx.compose.ui:ui-graphics")
  implementation("androidx.compose.ui:ui-text-google-fonts")
  implementation("androidx.compose.material:material-icons-core")
  implementation("androidx.compose.material3:material3")
  implementation("androidx.compose.foundation:foundation")
  implementation("androidx.activity:activity-compose:1.9.0")
  implementation("com.google.android.material:material:1.11.0")

  implementation("androidx.camera:camera-core:1.4.0")
  implementation("androidx.camera:camera-camera2:1.4.0")
  implementation("androidx.camera:camera-lifecycle:1.4.0")
  implementation("androidx.camera:camera-view:1.4.0")

  implementation("androidx.core:core-splashscreen:1.0.1")

  implementation("com.google.mlkit:face-detection:16.1.6")
  implementation("org.tensorflow:tensorflow-lite:2.16.1")

  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

  implementation("androidx.core:core-ktx:1.12.0")

  implementation("androidx.concurrent:concurrent-futures:1.1.0")
  implementation("com.google.guava:guava:31.1-android")

  implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
  implementation("com.google.firebase:firebase-auth")
  implementation("com.google.firebase:firebase-firestore")

  // 3FA
  add("threefaImplementation", "com.google.android.gms:play-services-location:21.3.0")
}
