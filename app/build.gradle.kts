import java.util.Properties
import java.io.FileInputStream

val isGitHub = System.getenv("CI") == "true"

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.androidx.navigation.safeargs)
    id("com.google.android.gms.oss-licenses-plugin")
}

android {
    namespace = "de.felsernet.android.eiskalt"
    compileSdk = 37

    defaultConfig {
        applicationId = "de.felsernet.android.eiskalt"
        minSdk = 24
        targetSdk = 37
        versionCode = 21
        versionName = "0.7.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (!isGitHub) {
                val releaseSignProperties = Properties()
                releaseSignProperties.load(FileInputStream(file("release-signing.properties")))

                storeFile =     file(releaseSignProperties["storeFile"] as String)
                storePassword = releaseSignProperties["storePassword"] as String
                keyAlias =      releaseSignProperties["keyAlias"] as String
                keyPassword =   releaseSignProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled   = true  // Enable code shrinking for release
            isShrinkResources = true  // Shrink resources
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // we don't have signing credential on github, so build unsigned
            if (isGitHub) {
                println("⚠️ WARNING: Running on GitHub — release signing is DISABLED.")
            } else {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
    }
    androidResources {
        // per-app language setting (Android 13+): the list of languages is built from the
        // values-* folders, the default language is set in res/resources.properties
        generateLocaleConfig = true
    }
    lint {
        // translation checks that are only warnings by default: fail on a missing placeholder
        // or a typo in a translation (missing/extra translations are errors anyway)
        error += setOf("StringFormatCount", "Typos")
    }
}

dependencies {
    // Firebase BOM and dependencies
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)

    // Other dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.oss.licenses)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.play.app.update.ktx)
    implementation(libs.coil)
    implementation(libs.coil.svg)

    // only used by other libraries: require a version without known security issues
    constraints {
        implementation(libs.guava)
    }

    // Test dependencies
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
