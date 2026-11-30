plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace="com.avekton.questgameextractor"; compileSdk=35
 defaultConfig { applicationId="com.avekton.questgameextractor"; minSdk=29; targetSdk=32; versionCode=1; versionName="1.0" }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" }
}
