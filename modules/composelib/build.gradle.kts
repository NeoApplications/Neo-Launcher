import com.android.build.api.dsl.LibraryExtension

/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android.buildFeatures.compose = true

extensions.configure<LibraryExtension> {
    compileSdk = 37
    compileSdkMinor = 2

    namespace = "com.android.launcher3.composelib"
    sourceSets {
        getByName("main") {
            java.directories.addAll(listOf("src"))
            kotlin.directories.addAll(listOf("src"))
            manifest.srcFile("AndroidManifest.xml")
            res.directories.addAll(listOf("res"))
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
}

dependencies {
    // Compose UI dependencies
    implementation(libs.compose.ui)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    //implementation(libs.compose.animation.core)
}
