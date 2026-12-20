plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.0.21"
}
android {
    namespace = "com.rotelbridge.diagnostics"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.rotelbridge.diagnostics"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.1.1"
    }
    buildFeatures { buildConfig = true }
    val signingPath = System.getenv("AMPBRIDGE_KEYSTORE")
    signingConfigs {
        if (!signingPath.isNullOrBlank()) {
            create("distribution") {
                storeFile = file(signingPath)
                storePassword = requireNotNull(System.getenv("AMPBRIDGE_STORE_PASSWORD"))
                keyAlias = "ampbridge"
                keyPassword = requireNotNull(System.getenv("AMPBRIDGE_STORE_PASSWORD"))
            }
        }
    }
    buildTypes {
        debug {
            if (!signingPath.isNullOrBlank()) signingConfig = signingConfigs.getByName("distribution")
            val physical = providers.gradleProperty("ampbridgePhysicalAcceptance").orNull == "true"
            buildConfigField("boolean", "PHYSICAL_ACCEPTANCE", physical.toString())
        }
        release {
            buildConfigField("boolean", "PHYSICAL_ACCEPTANCE", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies { testImplementation("junit:junit:4.13.2") }
