plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "dev.mobilevpn.preview"
 compileSdk = 35
 testBuildType = providers.gradleProperty("svcTestBuildType").getOrElse("debug")
 defaultConfig { applicationId = providers.gradleProperty("svcApplicationId").getOrElse("dev.ewnry.svc"); minSdk = 33; targetSdk = 35; versionCode = providers.gradleProperty("svcVersionCode").getOrElse("13").toInt(); versionName = providers.gradleProperty("svcVersionName").getOrElse("0.6.2"); testInstrumentationRunner = providers.gradleProperty("svcTestRunner").getOrElse("dev.mobilevpn.preview.CoreSmokeRunner"); ndk { abiFilters += "arm64-v8a" } }
 buildFeatures { compose = true }
 buildTypes {
  getByName("release") {
   isMinifyEnabled = true
   isShrinkResources = true
   // Keep updates compatible with the already distributed preview installation.
   signingConfig = signingConfigs.getByName("debug")
   proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
  }
 }
 packaging { jniLibs { useLegacyPackaging = true }; dex { useLegacyPackaging = true } }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("com.squareup.okhttp3:okhttp:4.12.0")
 implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0")
 implementation(files("libs/libv2ray.aar"))
 implementation("com.journeyapps:zxing-android-embedded:4.3.0")
 implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
 implementation(project(":backdrop"))
 implementation(platform("androidx.compose:compose-bom:2025.11.01"))
 implementation("androidx.activity:activity-compose:1.10.1")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended")
 implementation("com.google.android.material:material:1.12.0")
}
