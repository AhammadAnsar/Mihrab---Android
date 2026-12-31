import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import java.io.File

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

// Optional compact debug APK flag for slow-network sideloading:
//   ./gradlew :app:assembleDebug -Pmihrab.shrinkDebug=true
// Default is false for fast Android Studio & Google AI Studio debug iterations.
val shrinkDebugApk =
  providers.gradleProperty("mihrab.shrinkDebug")
    .map { it.equals("true", ignoreCase = true) }
    .getOrElse(false)

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.mihrab.mhqbtr"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  androidResources {
    localeFilters += listOf("bn", "en", "ar")
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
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
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      isCrunchPngs = false
      isMinifyEnabled = shrinkDebugApk
      isShrinkResources = shrinkDebugApk
      if (shrinkDebugApk) {
        proguardFiles(
          getDefaultProguardFile("proguard-android-optimize.txt"),
          "proguard-rules.pro",
          "proguard-debug.pro"
        )
      }
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  packaging {
    resources {
      excludes += setOf(
        "META-INF/LICENSE*",
        "META-INF/AL2.0",
        "META-INF/LGPL2.1",
        "META-INF/androidx/**",
        "META-INF/*.version",
        "DebugProbesKt.bin",
        "kotlin-tooling-metadata.json"
      )
    }
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
  arg("room.incremental", "true")
  arg("room.generateKotlin", "true")
}

/**
 * Environment-aware debug keystore bootstrapper (configuration-cache compatible).
 * - In Google AI Studio: `${rootDir}/debug.keystore` already exists -> immediate no-op.
 * - In local Android Studio / GitHub CI: reuses `~/.android/debug.keystore` if present,
 *   or generates a standard Android debug keystore (`androiddebugkey` / `android`) via keytool.
 *   Because `debug.keystore` is gitignored, private keys are never committed to Git.
 */
abstract class EnsureLocalDebugKeystoreTask : DefaultTask() {
  @get:Internal
  abstract val targetKeystorePath: Property<String>

  @get:Input
  abstract val userHomeDir: Property<String>

  @TaskAction
  fun ensureKeystore() {
    val target = File(targetKeystorePath.get())
    if (target.exists() && target.length() > 0L) {
      return
    }
    val studioDefault = File(userHomeDir.get(), ".android/debug.keystore")
    if (studioDefault.exists() && studioDefault.length() > 0L) {
      studioDefault.copyTo(target, overwrite = false)
      logger.lifecycle("Mihrab signing: reused local Android debug keystore from ${studioDefault.absolutePath}")
      return
    }
    val javaHome = System.getProperty("java.home")
    val exeSuffix = if (System.getProperty("os.name").lowercase().contains("win")) ".exe" else ""
    val keytool = File(javaHome, "bin/keytool$exeSuffix").takeIf { it.exists() }?.absolutePath ?: "keytool"
    val proc = ProcessBuilder(
      keytool,
      "-genkeypair",
      "-v",
      "-keystore", target.absolutePath,
      "-storepass", "android",
      "-alias", "androiddebugkey",
      "-keypass", "android",
      "-keyalg", "RSA",
      "-keysize", "2048",
      "-validity", "10000",
      "-dname", "CN=Android Debug,O=Android,C=US"
    ).redirectErrorStream(true).start()
    val output = proc.inputStream.bufferedReader().readText()
    val exit = proc.waitFor()
    if (exit != 0 || !target.exists()) {
      throw GradleException(
        "Unable to initialize local debug.keystore at ${target.absolutePath} (exit=$exit).\n" +
          "Ensure JDK keytool is available on PATH or run Android Studio once to create ~/.android/debug.keystore.\n" +
          output
      )
    }
    logger.lifecycle("Mihrab signing: created ephemeral local debug keystore at ${target.absolutePath}")
  }
}

/**
 * Prevents unsigned or misconfigured production release builds from failing cryptically
 * and guarantees release builds never silently fall back to debug credentials.
 */
abstract class VerifyReleaseSigningTask : DefaultTask() {
  @get:Input
  abstract val keystorePath: Property<String>

  @get:Input
  @get:Optional
  abstract val storePasswordPresent: Property<Boolean>

  @get:Input
  @get:Optional
  abstract val keyPasswordPresent: Property<Boolean>

  @TaskAction
  fun verify() {
    val path = keystorePath.get()
    val missing = mutableListOf<String>()
    if (!File(path).exists()) {
      missing += "Release keystore file not found at: $path (set KEYSTORE_PATH or place my-upload-key.jks in project root)"
    }
    if (storePasswordPresent.orNull != true) {
      missing += "Environment variable STORE_PASSWORD is missing or blank"
    }
    if (keyPasswordPresent.orNull != true) {
      missing += "Environment variable KEY_PASSWORD is missing or blank"
    }
    if (missing.isNotEmpty()) {
      throw GradleException(
        "Release signing credentials are incomplete (production builds will NEVER fall back to debug.keystore):\n" +
          missing.joinToString("\n") { " - $it" }
      )
    }
  }
}

val ensureLocalDebugKeystore =
  tasks.register<EnsureLocalDebugKeystoreTask>("ensureLocalDebugKeystore") {
    val ksPath = rootProject.layout.projectDirectory.file("debug.keystore").asFile.absolutePath
    targetKeystorePath.set(ksPath)
    userHomeDir.set(providers.systemProperty("user.home"))
    outputs.upToDateWhen {
      val f = File(ksPath)
      f.exists() && f.length() > 0L
    }
  }

val verifyReleaseSigning =
  tasks.register<VerifyReleaseSigningTask>("verifyReleaseSigning") {
    keystorePath.set(
      providers.environmentVariable("KEYSTORE_PATH")
        .orElse(rootProject.layout.projectDirectory.file("my-upload-key.jks").asFile.absolutePath)
    )
    storePasswordPresent.set(
      providers.environmentVariable("STORE_PASSWORD").map { it.isNotBlank() }.orElse(false)
    )
    keyPasswordPresent.set(
      providers.environmentVariable("KEY_PASSWORD").map { it.isNotBlank() }.orElse(false)
    )
  }

tasks.matching { it.name in setOf("validateSigningDebug", "packageDebug") }.configureEach {
  dependsOn(ensureLocalDebugKeystore)
}

tasks.matching { it.name in setOf("validateSigningRelease", "packageRelease", "signReleaseBundle") }.configureEach {
  dependsOn(verifyReleaseSigning)
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)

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

  "ksp"(libs.androidx.room.compiler)
}
