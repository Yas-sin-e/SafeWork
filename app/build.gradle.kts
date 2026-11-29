import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// google-services.json se télécharge depuis la console Firebase (plan Spark gratuit).
// Sans ce fichier, l'app de debug utilise la Firebase Local Emulator Suite (projet « demo-safework »).
val hasGoogleServices = file("google-services.json").exists()
if (hasGoogleServices) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

// Réglages lus dans gradle.properties (ou ~/.gradle/gradle.properties)
fun reglage(nom: String, defaut: String) = providers.gradleProperty(nom).orNull ?: defaut

android {
    namespace = "com.safework.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.safework.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("boolean", "FIREBASE_CONFIGURED", hasGoogleServices.toString())
        buildConfigField("String", "WORKER_URL", "\"${reglage("safework.workerUrl", "")}\"")
    }

    // Clé de signature : keystore.properties et le .jks restent hors de Git (voir .gitignore)
    val fichierCle = rootProject.file("keystore.properties")
    if (fichierCle.exists()) {
        val cle = Properties().apply { fichierCle.inputStream().use { load(it) } }
        signingConfigs {
            create("release") {
                storeFile = file(cle.getProperty("storeFile"))
                storePassword = cle.getProperty("storePassword")
                keyAlias = cle.getProperty("keyAlias")
                keyPassword = cle.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // true : l'app parle à la Firebase Local Emulator Suite (10.0.2.2) au lieu du vrai projet
            buildConfigField("boolean", "USE_EMULATORS", reglage("safework.useEmulators", (!hasGoogleServices).toString()))
        }
        release {
            buildConfigField("boolean", "USE_EMULATORS", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            if (fichierCle.exists()) signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.exifinterface)
    implementation(libs.material)

    // Firebase (plan Spark) : authentification, base de données, push, IA Gemini
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.ai)

    implementation(libs.mlkit.image.labeling)    // IA sur le téléphone (hors-ligne)
    implementation(libs.play.services.location) // GPS
    implementation(libs.mpandroidchart)         // graphiques du tableau de bord

    testImplementation(libs.junit)
    testImplementation(libs.org.json)   // vrai org.json pour tester la lecture des réponses Gemini
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
}
