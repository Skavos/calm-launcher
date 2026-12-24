import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// ---------------------------------------------------------------------------
// Versioning: the release workflow passes -Pcalm.versionName=X.Y.Z (from the
// v* tag). versionCode is derived from it, so it always increases with the
// semantic version (required for Obtainium updates).
// ---------------------------------------------------------------------------
val appVersionName: String = providers.gradleProperty("calm.versionName").getOrElse("0.0.1")

fun versionCodeFor(versionName: String): Int {
    val parts = versionName.substringBefore('-').split('.').map { it.toIntOrNull() }
    require(parts.size == 3 && parts.all { it != null && it in 0..999 }) {
        "calm.versionName must be MAJOR.MINOR.PATCH (each 0..999), got '$versionName'"
    }
    val (major, minor, patch) = parts.map { it!! }
    return major * 1_000_000 + minor * 1_000 + patch
}

// ---------------------------------------------------------------------------
// Release signing: only configured when the release workflow provides the
// keystore via environment variables. Without them the release APK is
// unsigned and CI still succeeds.
// ---------------------------------------------------------------------------
val releaseKeystorePath: String? = providers.environmentVariable("KEYSTORE_PATH").orNull

android {
    namespace = "io.github.skavos.calmlauncher"
    compileSdk = libs.versions.compileSdk.get().toInt()
    // Compose 1.13 requires compiling against Android API 37.1+.
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "io.github.skavos.calmlauncher"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionName = appVersionName
        versionCode = versionCodeFor(appVersionName)
    }

    signingConfigs {
        // Shared, non-secret debug key so CI-built debug APKs install over each other
        // (a per-runner random debug key would force an uninstall on every update).
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        // Curbox's local API (src/main/aidl); on-device Binder only.
        aidl = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
        // targetSdk 36 is a deliberate choice (see AGENTS.md), not an oversight.
        disable += "OldTargetApi"
    }

    // No Google-encrypted dependency metadata blob in the APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)
}

// ---------------------------------------------------------------------------
// Privacy guard: fail the build if the merged manifest of any variant declares
// a forbidden permission (e.g. pulled in transitively by a dependency).
// ---------------------------------------------------------------------------
val forbiddenPermissions = listOf("android.permission.INTERNET")

abstract class ForbiddenPermissionsCheck : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @get:Input
    abstract val forbidden: ListProperty<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = mergedManifest.get().asFile.readText()
        val declared = Regex("""<uses-permission(?:-sdk-23)?\b[^>]*?android:name\s*=\s*"([^"]+)"""")
            .findAll(manifest)
            .map { it.groupValues[1] }
            .toSortedSet()
        val violations = forbidden.get().filter { it in declared }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Forbidden permission(s) in merged manifest: $violations. " +
                    "Find the dependency that adds them (processManifest report) and remove it.",
            )
        }
        report.get().asFile.writeText(declared.joinToString(separator = "\n", postfix = "\n"))
    }
}

androidComponents {
    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        val permissionCheck = tasks.register<ForbiddenPermissionsCheck>(
            "check${variantName}ForbiddenPermissions",
        ) {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            forbidden.set(forbiddenPermissions)
            report.set(layout.buildDirectory.file("reports/permissions/${variant.name}.txt"))
        }
        tasks.matching { it.name == "assemble$variantName" || it.name == "check" }
            .configureEach { dependsOn(permissionCheck) }
    }
}
