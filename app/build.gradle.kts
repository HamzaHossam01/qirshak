import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.qirshak.app"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.qirshak.app"
    minSdk = 26
    targetSdk = 36
    versionCode = 75
    versionName = "1.0.6"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      // Release signing reads from gradle.properties (user-level, git-ignored) or the environment.
      // No secret is ever committed to the repo.
      fun signingValue(key: String): String? =
        (project.findProperty(key) as String?)?.takeIf { it.isNotBlank() }
          ?: System.getenv(key)?.takeIf { it.isNotBlank() }
      val keystorePath = signingValue("QIRSHAK_STORE_FILE")
        ?: signingValue("KEYSTORE_PATH")
        ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = signingValue("QIRSHAK_STORE_PASSWORD") ?: signingValue("STORE_PASSWORD")
      keyAlias = signingValue("QIRSHAK_KEY_ALIAS") ?: "upload"
      keyPassword = signingValue("QIRSHAK_KEY_PASSWORD") ?: signingValue("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      // R8 is the heaviest step on a small build machine; -Pqirshak.skipMinify=true
      // produces a signed, installable release without it for test builds.
      val skipMinify = (project.findProperty("qirshak.skipMinify") as String?)?.toBoolean() == true
      isCrunchPngs = true
      // Native OCR libraries ship with symbols we never ship; stripping them keeps
      // the test build inside the 25 MB delivery limit.
      ndk { debugSymbolLevel = "none" }
      isMinifyEnabled = !skipMinify
      isShrinkResources = !skipMinify
      isDebuggable = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Signing is applied only when a release keystore is actually present. On a machine
      // without the keystore (CI) the release output stays unsigned, so the build still runs.
      val releaseSigning = signingConfigs.getByName("release")
      val keystorePresent = releaseSigning.storeFile?.exists() == true &&
        !releaseSigning.storePassword.isNullOrBlank()
      if (keystorePresent) {
        signingConfig = releaseSigning
      }
      // CI never sees the release key. The e2e build (-Pqirshak.e2eSigning=true) signs the
      // same release variant with the debug key so the emulator can install it. This never
      // runs for a real build: the flag is only passed by the emulator job.
      if ((project.findProperty("qirshak.e2eSigning") as String?)?.toBoolean() == true) {
        signingConfig = signingConfigs.getByName("debugConfig")
      }
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  packaging {
    // المكتبات الأصلية تتخزن مضغوطة جوه الـAPK: بيقلل الحجم بحوالي 10 ميجا،
    // والأندرويد بيفكّها وقت التثبيت.
    jniLibs {
      useLegacyPackaging = true
    }
  }
  defaultConfig {
    ndk {
      // نسخة واحدة عالمية: كل الأجهزة اللي حمزة بيبعتها لأصحابه لازم تتركب.
      // arm64-v8a للهواتف الجديدة، armeabi-v7a للقديمة، x86_64 للمحاكيات وأجهزة الكروم.
      // x86_64 كان للماكينات الوهمية بس: شيلناه لأنه كان بيضيف ~19 ميجا للـAPK
      // ومحدش من مستخدمي التطبيق محتاجه.
      // The CI emulator is x86_64. That ABI is added only for the e2e build
      // (-Pqirshak.e2eAbi=true), so the APK people download keeps the two arm ABIs.
      val e2eAbi = (project.findProperty("qirshak.e2eAbi") as String?)?.toBoolean() == true
      abiFilters += if (e2eAbi) listOf("arm64-v8a", "armeabi-v7a", "x86_64") else listOf("arm64-v8a", "armeabi-v7a")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      // Robolectric fetches its android-all jar itself at test time, outside Gradle's
      // repositories. Point it at the same mirror so a 429 from Maven Central cannot stall the
      // suite.
      all { test ->
        test.systemProperty(
          "robolectric.dependency.repo.url",
          "https://maven-central.storage-download.googleapis.com/maven2/",
        )
      }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  androidResources {
    generateLocaleConfig = true
    // موديلات OCR بتتقرا مباشرة من الـassets، فمش عايزينها مضغوطة.
    noCompress += listOf("onnx")
  }
  bundle {
    language {
      enableSplit = false
    }
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // ONNX Runtime: بيشغّل موديلات OCR على الجهاز (كشف النص + التعرف العربي).
  implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // implementation(libs.firebase.firestore)
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.play.services.auth)
  // ML Kit text recognition removed: Tesseract (bundled Arabic + Latin data) is
  // the only OCR engine, which keeps the APK small and needs no Play services.
  // implementation(libs.mlkit.text.recognition)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  implementation(libs.androidx.documentfile)
  implementation(libs.koin.android)
  implementation(libs.sqlcipher.android)
  implementation(libs.koin.androidx.compose)
  implementation(libs.koin.androidx.workmanager)
  // implementation(libs.vosk.android)
  implementation(libs.tesseract.android)
  // PDF text extraction for bank statements: pure Java, no native code, no network.
  implementation(libs.pdfbox.android)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

// The English site screenshots are slow renders that CI runs on their own, so the
// normal unit-test task skips them unless the build is asked for them explicitly.
tasks.withType<Test>().configureEach {
  if (!project.hasProperty("withShots")) {
    filter { excludeTestsMatching("com.qirshak.app.shots.*") }
  }
  // Robolectric mounts the android-all jar once per test JVM; two JVMs starting together race on
  // that mount and one dies with FileSystemAlreadyExistsException before a single test runs
  // (it took the whole suite down on 23 Dec). One fork removes the race.
  maxParallelForks = 1
  // كل كلاس اختبار في JVM جديد: Robolectric بيفتح jars الخطوط والـICU لكل sandbox،
  // ومع عشرات الكلاسات في نفس الـJVM كان بيوصل لحالة معلّقة (الرن اللي قعد ٢٥ دقيقة
  // على SharedMessageAutoParseTest). الـfork بيمنع التراكم ده ويتكلف ثواني لكل كلاس.
  forkEvery = 1
  // ٥١٢ ميجا (الافتراضي) مش كفاية لـRobolectric مع Compose وRoom: الـJVM بيقعد يلمّ
  // في الـGC ويبان معلّق بدل ما يفشل، والرن كان بيقعد على الـrunner لحد ما الـstep يموت.
  maxHeapSize = "2g"
  // A failing test must say what it expected and what it got, and a run must stop at the first
  // failure instead of sitting on the runner until the step times out.
  testLogging {
    events("started", "failed")
    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
  }
  failFast = true
}
