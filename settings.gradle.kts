pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    // نفس سبب الـmirror تحت: Maven Central بترد 429 على الـCI. المرآة بتخدم نفس
    // الـplugin markers، والـrunner بيوصل لـGoogle (بيحمّل منه الـSDK في نفس الرن).
    maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
    mavenCentral()
    gradlePluginPortal()
  }
}

// CI installs JDK 21 explicitly; no toolchain download resolver is needed.

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    // Maven Central answers CI with 429 Too Many Requests under repeated builds. The Google
    // mirror serves the same artifacts; mavenCentral stays as the fallback.
    maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
    mavenCentral()
    // tesseract4android (Arabic OCR on device) is published through JitPack only.
    maven { url = uri("https://jitpack.io") }
  }
}

rootProject.name = "Qirshak"

include(":app")
