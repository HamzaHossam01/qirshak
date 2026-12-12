pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

// CI installs JDK 21 explicitly; no toolchain download resolver is needed.

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    // tesseract4android (Arabic OCR on device) is published through JitPack only.
    maven { url = uri("https://jitpack.io") }
  }
}

rootProject.name = "Qirshak"

include(":app")
