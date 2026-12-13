package io.github.laeva95.weatheralert;

import android.content.Context;

import androidx.annotation.NonNull;

import com.google.gson.Gson;

import io.github.laeva95.weatheralert.data.auth.AuthInterceptor;
import io.github.laeva95.weatheralert.data.auth.KeystoreTokenStorage;
import io.github.laeva95.weatheralert.data.auth.SessionManager;
import io.github.laeva95.weatheralert.data.auth.TokenAuthenticator;
import io.github.laeva95.weatheralert.data.auth.TokenStorage;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;
import io.github.laeva95.weatheralert.data.remote.AuthApi;
import io.github.laeva95.weatheralert.data.location.AndroidLocationSource;
import io.github.laeva95.weatheralert.data.location.LocationSource;
import io.github.laeva95.weatheralert.data.remote.DeviceApi;
import io.github.laeva95.weatheralert.data.remote.ErrorLogInterceptor;
import io.github.laeva95.weatheralert.data.remote.GsonFactory;
import io.github.laeva95.weatheralert.data.remote.HistoryApi;
import io.github.laeva95.weatheralert.data.remote.MemberApi;
import io.github.laeva95.weatheralert.data.remote.SubscriptionApi;
import io.github.laeva95.weatheralert.data.remote.WeatherApi;
import io.github.laeva95.weatheralert.data.repository.ApiExecutor;
import io.github.laeva95.weatheralert.data.repository.AuthRepository;
import io.github.laeva95.weatheralert.data.repository.DeviceRepository;
import io.github.laeva95.weatheralert.data.repository.HistoryRepository;
import io.github.laeva95.weatheralert.data.repository.MemberRepository;
import io.github.laeva95.weatheralert.data.repository.PreferenceSettingsStorage;
import io.github.laeva95.weatheralert.data.repository.SettingsStorage;
import io.github.laeva95.weatheralert.data.repository.SubscriptionRepository;
import io.github.laeva95.weatheralert.data.repository.WeatherRepository;
import io.github.laeva95.weatheralert.push.FirebasePushRegistration;
import io.github.laeva95.weatheralert.push.PushRegistration;

import java.time.Duration;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * 앱 전체에서 하나씩만 필요한 객체를 만들어 연결한다 (수동 의존성 주입).
 * 스프링의 @Configuration + @Bean이 하는 일을 직접 하는 셈이다.
 */
public final class AppContainer {

    public final SessionManager session;
    public final AuthRepository authRepository;
    public final WeatherRepository weatherRepository;
    public final SubscriptionRepository subscriptionRepository;
    public final HistoryRepository historyRepository;
    public final MemberRepository memberRepository;
    public final DeviceRepository deviceRepository;
    public final MemberApi memberApi;
    public final LocationSource locationSource;

    public AppContainer(@NonNull Context context) {
        this(BuildConfig.BASE_URL, new KeystoreTokenStorage(context), new PreferenceSettingsStorage(context),
                new FirebasePushRegistration(), new AndroidLocationSource(context));
    }

    /** 테스트에서는 가짜 서버 주소, 메모리 저장소, 가짜 푸시와 위치를 넣는다. */
    AppContainer(@NonNull String baseUrl, @NonNull TokenStorage storage, @NonNull SettingsStorage settings,
                 @NonNull PushRegistration push, @NonNull LocationSource locationSource) {
        this.locationSource = locationSource;
        Gson gson = GsonFactory.create();
        ApiErrorParser errorParser = new ApiErrorParser(gson);
        ApiExecutor executor = new ApiExecutor(errorParser);
        session = new SessionManager(storage);

        // 인증 API용: 토큰을 붙이지 않고, 401이어도 재발급하지 않는다.
        OkHttpClient authClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(10))
                // 예보 조회는 서버가 기상청에 다시 시도하느라 오래 걸릴 수 있다.
                .readTimeout(Duration.ofSeconds(30))
                // OkHttp는 연결이 끊기면 요청을 조용히 다시 보낼 수 있다. 재발급이 두 번 가면
                // 이미 쓴 Refresh Token이 되어 로그인이 풀리고, 가입은 "이미 가입된 이메일"이 되므로 끈다.
                .retryOnConnectionFailure(false)
                .addInterceptor(new ErrorLogInterceptor())
                .build();
        AuthApi authApi = retrofit(baseUrl, authClient, gson).create(AuthApi.class);

        // 나머지 API용: 토큰을 붙이고, 만료되면 재발급 후 재시도한다.
        // newBuilder()로 만들면 연결과 스레드를 위 클라이언트와 함께 쓴다.
        OkHttpClient apiClient = authClient.newBuilder()
                .retryOnConnectionFailure(true)
                .addInterceptor(new AuthInterceptor(session))
                .authenticator(new TokenAuthenticator(session, authApi, errorParser))
                .build();
        Retrofit api = retrofit(baseUrl, apiClient, gson);

        deviceRepository = new DeviceRepository(api.create(DeviceApi.class), session, settings, push, executor);
        authRepository = new AuthRepository(authApi, session, deviceRepository, executor);
        weatherRepository = new WeatherRepository(api.create(WeatherApi.class), executor, settings);
        subscriptionRepository = new SubscriptionRepository(api.create(SubscriptionApi.class), executor);
        historyRepository = new HistoryRepository(api.create(HistoryApi.class), executor);
        memberApi = api.create(MemberApi.class);
        memberRepository = new MemberRepository(memberApi, executor);
    }

    private static Retrofit retrofit(String baseUrl, OkHttpClient client, Gson gson) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();
    }
}
