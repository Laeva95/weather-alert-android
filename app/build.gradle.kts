plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.laeva95.weatheralert"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.laeva95.weatheralert"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // 에뮬레이터에서 본 내 PC의 서버. Retrofit 규칙 때문에 주소는 /로 끝나야 한다.
            buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8080/\"")
        }
        release {
            buildConfigField("String", "BASE_URL", "\"https://myweather-test.duckdns.org/\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    buildFeatures {
        buildConfig = true // BuildConfig.BASE_URL 생성
        viewBinding = true // findViewById 대신 타입이 있는 화면 클래스 생성
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.activity) // EdgeToEdge: 화면을 상태바 영역까지 넓게 쓰기
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
