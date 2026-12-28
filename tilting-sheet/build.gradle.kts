plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("maven-publish")
}

group = "com.tiltingsheet"
version = "1.0.0"

android {
    namespace = "com.tiltingsheet"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.google.android.material:material:1.12.0")

    testImplementation("junit:junit:4.13.2")
}

afterEvaluate {
    publishing {
        publications {
            register<MavenPublication>("release") {
                groupId = "com.tiltingsheet"
                artifactId = "tilting-sheet"
                version = "1.0.0"
                from(components["release"])

                pom {
                    name.set("TiltingSheet")
                    description.set("Depth-scaling and 3D tilting bottom sheet library for Kotlin Android (Jetpack Compose & Views/Fragments) with nested stacking and haptic drag detent.")
                    url.set("https://github.com/kaustabhws/tilting-sheet-kotlin")

                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://opensource.org/licenses/MIT")
                        }
                    }

                    developers {
                        developer {
                            id.set("tiltingsheet")
                            name.set("TiltingSheet Maintainers")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.com/kaustabhws/tilting-sheet-kotlin.git")
                        developerConnection.set("scm:git:ssh://github.com/kaustabhws/tilting-sheet-kotlin.git")
                        url.set("https://github.com/kaustabhws/tilting-sheet-kotlin")
                    }
                }
            }
        }
    }
}
