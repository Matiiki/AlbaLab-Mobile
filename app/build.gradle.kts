plugins {
    jacoco
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

jacoco {
    toolVersion = "0.8.13"
}

tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(21))
    })
}

tasks.register<JacocoReport>("coverageDebugLogic") {
    group = "verification"
    description = "Genera cobertura JVM de la lógica de AlbaLab."
    dependsOn("testDebugUnitTest")
    executionData.from(layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"))
    classDirectories.from(fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
        include(
            "com/example/albalab/ui/viewmodel/**",
            "com/example/albalab/data/repository/**",
            "com/example/albalab/core/**",
            "com/example/albalab/data/remote/ApiErrorsKt*",
            "com/example/albalab/data/remote/RetrofitClient*"
        )
    })
    sourceDirectories.from("src/main/java")
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}

android {
    namespace = "com.example.albalab"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.albalab"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    buildFeatures {
        compose = true
    }
}

dependencies {

    // ROOM
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // RETROFIT - conexión con backend
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // ICONOS MATERIAL
    implementation("androidx.compose.material:material-icons-extended")

    // BIOMETRÍA
    implementation("androidx.biometric:biometric:1.2.0-alpha05")

    // COIL - imágenes
    implementation("io.coil-kt:coil-compose:2.6.0")

    // COMPOSE
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // LIFECYCLE / VIEWMODEL
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // ANDROID
    implementation(libs.androidx.core.ktx)

    // TEST
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.13.17")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
