// build.gradle.kts (Project: LearnLink) - সংশোধিত

plugins {
    // Android Application plugin
    id("com.android.application") version "8.1.0" apply false

    // Kotlin plugin: Compose Compiler 1.4.3 এর জন্য 1.8.10 দরকার
    id("org.jetbrains.kotlin.android") version "1.8.10" apply false // <<< --- ভার্সন ঠিক করা হলো

    // Google Services (Firebase) plugin
    id("com.google.gms.google-services") version "4.4.1" apply false // ঠিক আছে
}
buildscript {
    repositories {
        google()  // Firebase ব্যবহারের জন্য প্রয়োজন
        mavenCentral()
    }
    dependencies {
        classpath("com.google.gms:google-services:4.4.0") // Google Services প্লাগইন
    }
}
