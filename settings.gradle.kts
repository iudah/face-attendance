pluginManagement {
  repositories {
    // maven {
    //      url = uri("/data/data/com.termux/files/home/storage/shared/Jay/app-dev/downloads")
    // }
    gradlePluginPortal()
    google()
    mavenCentral()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    // maven {
    //      url = uri("/data/data/com.termux/files/home/storage/shared/Jay/app-dev/downloads")
    // }
    google()
    mavenCentral()
    // Direct Sonatype / Maven Central mirror URL (bypasses apache.org alias)
    maven { url = uri("https://repo1.maven.org/maven2/") }

    // Official JetBrains Space Repository (since they build Coroutines)
    maven { url = uri("https://jetbrains.space") }

    // AWS Global Maven Mirror
    maven { url = uri("https://gradle.org") }
  }
}

rootProject.name = "face_rec_app"

include(":app")
