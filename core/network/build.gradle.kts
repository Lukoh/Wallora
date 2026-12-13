import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}

android {
    namespace = "com.goforer.wallora.core.network"
    compileSdk = 36

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")

        fun prop(key: String): String = localProps.getProperty(key, "").trim().also {
            require(it.none { c -> c == '"' || c == '\\' || c.isISOControl() })
        }
        buildConfigField("String", "AUTH_BRIDGE", "\"${prop("AUTH_BRIDGE")}\"")
        buildConfigField("boolean", "USE_UNSPLASH", prop("UNSPLASH_APPROVED").toBoolean().toString())

        buildConfigField("String", "UNSPLASH_ACCESS_KEY", "\"${prop("UNSPLASH_ACCESS_KEY")}\"")

        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${prop("GOOGLE_WEB_CLIENT_ID")}\"")
        buildConfigField("String", "FACEBOOK_APP_ID", "\"${prop("FACEBOOK_APP_ID")}\"")

        buildConfigField("String", "KAKAO_REST_API_KEY", "\"${prop("KAKAO_REST_API_KEY")}\"")
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlin.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}

dependencies { testImplementation(libs.junit) }
