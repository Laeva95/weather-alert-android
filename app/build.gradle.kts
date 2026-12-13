plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services) // app/google-services.json을 읽어 Firebase 설정을 앱에 넣는다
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
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // 에뮬레이터에서 본 내 PC의 서버. Retrofit 규칙 때문에 주소는 /로 끝나야 한다.
            buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8080/\"")
        }
        release {
            buildConfigField("String", "BASE_URL", "\"https://myweather-test.duckdns.org/\"")
            // 코드 최적화(R8)를 끈다. 일부 패키지에만 적용하는 기본 설정에서는 앱이 켜지자마자 종료된다(IllegalAccessError).
            // 다시 켤 때는 release APK를 설치해서 모든 화면을 확인해야 한다. 빌드 성공만으로는 알 수 없다.
            optimization {
                enable = false
            }
        }
    }
    buildFeatures {
        buildConfig = true // BuildConfig.BASE_URL 생성
        viewBinding = true // findViewById 대신 타입이 있는 화면 클래스 생성
    }
    testOptions {
        // PC에서 도는 단위 테스트에는 안드로이드가 없다. Log 같은 호출이 예외 대신 기본값을 돌려주게 한다.
        unitTests.isReturnDefaultValues = true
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
    implementation(libs.lifecycle.livedata) // 로그인 상태를 화면이 관찰
    implementation(libs.lifecycle.viewmodel) // 화면이 회전해도 상태 유지
    implementation(libs.navigation.fragment) // 화면 이동
    implementation(libs.navigation.ui) // 하단 탭, 상단바를 화면 이동과 연결
    implementation(libs.recyclerview) // 긴 목록
    implementation(libs.swiperefreshlayout) // 목록을 당겨서 새로 고침
    implementation(libs.viewpager2) // 좌우로 밀어 날짜 이동
    implementation(libs.retrofit) // 인터페이스 선언만으로 API 호출
    implementation(libs.retrofit.converter.gson) // JSON ↔ 자바 객체
    implementation(libs.okhttp) // Interceptor, Authenticator를 직접 사용
    implementation(libs.firebase.messaging) // 앱 푸시(FCM) 받기
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver) // 테스트용 가짜 서버
    testImplementation(libs.arch.core.testing) // LiveData를 테스트에서 바로 실행
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
