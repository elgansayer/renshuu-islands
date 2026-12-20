import com.android.build.api.variant.ApplicationAndroidComponentsExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Release identity stays configurable: -PriApplicationId=... -PriVersionCode=... -PriVersionName=...
val riApplicationId = providers.gradleProperty("riApplicationId").orElse("com.elgansayer.shimasanpo")
val riVersionCode = providers.gradleProperty("riVersionCode").orElse("1")
val riVersionName = providers.gradleProperty("riVersionName").orElse("1.0.0")
// Optional release signing, supplied only from outside source control (e.g. ~/.gradle/gradle.properties
// or -P flags). Without riStoreFile the release APK is built unsigned.
val riStoreFile = providers.gradleProperty("riStoreFile").orNull

android {
    namespace = "com.elgansayer.shimasanpo"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = riApplicationId.get()
        minSdk = 26
        targetSdk = 37
        versionCode = riVersionCode.get().toInt()
        versionName = riVersionName.get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // The web reference version this build ports (Sites version 8).
        buildConfigField("String", "REFERENCE_COMMIT", "\"fae298609381868676aed0bc3a00c3d05c0952f2\"")
    }

    if (riStoreFile != null) signingConfigs.create("ri") {
        storeFile = file(riStoreFile)
        storePassword = providers.gradleProperty("riStorePassword").orNull
        keyAlias = providers.gradleProperty("riKeyAlias").orNull
        keyPassword = providers.gradleProperty("riKeyPassword").orNull
    }

    buildTypes {
        debug {
            applicationIdSuffix = ""
        }
        release {
            // Unsigned unless a signing config is supplied outside source control.
            if (riStoreFile != null) signingConfig = signingConfigs.getByName("ri")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Room schema JSON for migration tests.
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
    packaging {
        resources.excludes += setOf("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module")
    }
}

kotlin { jvmToolchain(21) }

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

/** Builds assets/content/content.db from ../data with the :contentgen validator. */
abstract class ContentDbTask : JavaExec() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dataDir: DirectoryProperty
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty
}

val contentGen: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
    }
}

val contentDb = tasks.register<ContentDbTask>("generateContentDb") {
    group = "build"
    description = "Validates ../data/*.json and packages it as a read-only SQLite database."
    dataDir.set(rootProject.layout.projectDirectory.dir("../data"))
    outputDir.set(layout.buildDirectory.dir("generated/contentAssets"))
    classpath = contentGen
    mainClass.set("com.elgansayer.shimasanpo.contentgen.MainKt")
    val d = dataDir
    val o = outputDir
    argumentProviders.add(CommandLineArgumentProvider { listOf(d.get().asFile.absolutePath, o.get().asFile.absolutePath) })
    maxHeapSize = "2g"
}

extensions.getByType<ApplicationAndroidComponentsExtension>().onVariants { variant ->
    variant.sources.assets?.addGeneratedSourceDirectory(contentDb, ContentDbTask::outputDir)
}

dependencies {
    contentGen(project(":contentgen"))
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room.testing)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.room.testing)
}
