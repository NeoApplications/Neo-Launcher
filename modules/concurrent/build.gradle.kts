import com.android.build.api.dsl.LibraryExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.library)
}

extensions.configure<LibraryExtension> {
    compileSdk = 37
    compileSdkMinor = 2
    namespace = "com.android.launcher3.concurrent"

    sourceSets {
        getByName("main") {
            kotlin.directories.add("src")
            java.directories.add("src")
            aidl.directories.add("src")
        }
    }
    buildTypes {
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        register("neo") {
        }
        release {
        }
    }

    buildFeatures {
        aidl = true
    }

}


val FRAMEWORK_PREBUILTS_DIR = "$rootDir/prebuilt/libs"
val addFrameworkJar = { name: String ->
    val frameworkJar = File(FRAMEWORK_PREBUILTS_DIR, name)
    if (!frameworkJar.exists()) {
        throw IllegalArgumentException("Framework jar path ${frameworkJar.path} doesn't exist")
    }
    gradle.projectsEvaluated {
        tasks.withType<JavaCompile>().configureEach {
            classpath = files(frameworkJar, classpath)
        }
        tasks.withType<KotlinCompile>().configureEach {
            libraries.setFrom(files(frameworkJar, libraries))
        }
    }
    dependencies {
        compileOnly(files(frameworkJar))
    }
}
addFrameworkJar("framework-16.jar")
dependencies {
    implementation(libs.hilt.compiler)
    implementation(libs.java.inject)
    implementation(libs.guava)
    //implementation(project(":dagger"))
}