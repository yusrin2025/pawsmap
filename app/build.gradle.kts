import java.util.Properties
plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.pawsmap.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.pawsmap.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        val props = Properties()
        val lp = rootProject.file("local.properties")
        if (lp.exists()) lp.inputStream().use { stream -> props.load(stream) }
        if (lp.exists()) lp.inputStream().use { props.load(it) }
        manifestPlaceholders["MAPS_API_KEY"] = props.getProperty("MAPS_API_KEY", "")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    implementation("com.google.android.gms:play-services-maps:19.2.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.google.android.material:material:1.12.0")
}