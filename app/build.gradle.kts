plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val appVersionCode = providers.gradleProperty("appVersionCode").orElse("1").get().toInt()
android {
 namespace="com.avekton.questgameextractor"; compileSdk=35
 defaultConfig { applicationId="com.avekton.questgameextractor"; minSdk=29; targetSdk=32; versionCode=appVersionCode; versionName="1.$appVersionCode" }
 signingConfigs { create("qgeRelease") { storeFile=rootProject.file("qge-release.keystore"); storePassword="qge-update-key"; keyAlias="qge"; keyPassword="qge-update-key" } }
 buildTypes { getByName("debug") { signingConfig=signingConfigs.getByName("qgeRelease") } }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" }
}
dependencies { implementation("androidx.core:core-ktx:1.15.0") }
