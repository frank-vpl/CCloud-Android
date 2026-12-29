plugins { id("com.android.application") }

val legacy = providers.gradleProperty("legacy").orNull == "true"
val keyPath = System.getenv("CCLOUD_KEYSTORE")
val password = System.getenv("CCLOUD_PASSWORD")
android {
    namespace = "com.hosseinpira.ccloud"
    compileSdk = 37
    buildToolsVersion = "37.0.0"
    buildFeatures { buildConfig = true }
    defaultConfig {
        applicationId = "com.hosseinpira.ccloud"
        minSdk = 23
        targetSdk = 37
        versionCode = 20210
        versionName = "2.2.10"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (!keyPath.isNullOrBlank() && !password.isNullOrBlank()) {
            create("privateRelease") {
                storeFile = file(requireNotNull(keyPath))
                storeType = "PKCS12"
                storePassword = password
                keyAlias = System.getenv("CCLOUD_KEY_ALIAS") ?: "CCloud"
                keyPassword = System.getenv("CCLOUD_KEY_PASSWORD") ?: password
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }
    buildTypes { release { signingConfig = signingConfigs.findByName("privateRelease") } }
    sourceSets.getByName("test").kotlin.srcDir(if (legacy) "src/legacy" else "src/modern")
    testOptions { unitTests.isIncludeAndroidResources = true }
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    maxHeapSize = "3g"
    maxParallelForks = 1
    jvmArgs("--add-opens=java.base/java.io=ALL-UNNAMED")
}

dependencies {
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.core:core:1.8.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation(if (legacy) "org.robolectric:robolectric:4.14.1" else "org.robolectric:robolectric:4.18.1")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
