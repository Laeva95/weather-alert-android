package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.SessionManager;
import io.github.laeva95.weatheralert.data.remote.DeviceApi;
import io.github.laeva95.weatheralert.data.remote.dto.DeviceRequest;
import io.github.laeva95.weatheralert.push.PushRegistration;

import java.util.concurrent.TimeUnit;

import retrofit2.Call;

/**
 * 이 기기를 푸시 받을 기기로 서버에 등록하고 해제한다.
 *
 * <p>등록은 항상 FCM을 거친다: {@link #register} → FCM → {@link #onRegistered} → 서버.
 * FID가 바뀌었을 때도 FCM이 onRegistered를 부르므로 서버에 보내는 곳은 한 곳뿐이다.
 */
public final class DeviceRepository {

    /** 로그아웃 버튼을 누르고 기다리게 할 수 있는 시간 */
    private static final long UNREGISTER_TIMEOUT_SECONDS = 3;

    private final DeviceApi api;
    private final SessionManager session;
    private final SettingsStorage settings;
    private final PushRegistration push;
    private final ApiExecutor executor;

    /** 앱을 켠 뒤 서버 등록까지 성공했는지 */
    private volatile boolean registered;
    /** 해제를 시작한 뒤 늦게 도착한 FCM 응답이 기기를 다시 등록하지 않게 한다. */
    private volatile boolean unregistering;

    public DeviceRepository(@NonNull DeviceApi api, @NonNull SessionManager session,
                            @NonNull SettingsStorage settings, @NonNull PushRegistration push,
                            @NonNull ApiExecutor executor) {
        this.api = api;
        this.session = session;
        this.settings = settings;
        this.push = push;
        this.executor = executor;
    }

    /** 로그인 직후에 부른다. */
    public void register() {
        registered = false;
        unregistering = false;
        push.register();
    }

    /**
     * 앱 화면이 보일 때마다 부른다. 끝내지 못한 일이 있을 때만 다시 한다.
     * <ul>
     *   <li>로그인해 있으면: 앱을 켠 뒤 처음이거나 지난번에 실패했을 때 등록</li>
     *   <li>로그아웃했으면: 인터넷이 끊긴 채 로그아웃했을 수 있으므로 FCM 해제. 이미 해제됐으면 아무 일도 없다</li>
     * </ul>
     * 로그인이 저절로 풀린 경우(만료)에는 해제하지 않는다. 사용자가 그만 받겠다고 한 것이 아니어서 알림은 계속 온다.
     */
    public void sync() {
        if (session.getTokens() == null) {
            if (settings.getInstallationId() == null) {
                push.unregister();
            }
        } else if (!registered && !unregistering) {
            push.register();
        }
    }

    /** FCM이 이 기기의 FID를 알려 줄 때 불린다. 화면 스레드가 아닐 수 있다. */
    public void onRegistered(@NonNull String installationId) {
        if (session.getTokens() == null || unregistering) {
            return;
        }
        settings.setInstallationId(installationId);
        // 실패해도 알리지 않는다. 다음에 앱 화면이 보일 때 sync가 다시 시도한다.
        executor.execute(api.register(new DeviceRequest(installationId)),
                result -> registered = result.status == Resource.Status.SUCCESS);
    }

    /**
     * 로그아웃하기 전에, 토큰이 아직 있을 때 부른다. 서버 요청이 실패해도 done은 반드시 한 번 실행된다.
     * 서버가 모르더라도 FCM 등록을 해제하면 이 기기로 푸시가 오지 않고, 서버는 다음 발송 때 기기를 지운다.
     */
    public void unregister(@NonNull Runnable done) {
        unregistering = true;
        registered = false;
        String installationId = settings.getInstallationId();
        if (installationId == null) {
            finishUnregister(done);
            return;
        }
        Call<Void> call = api.unregister(installationId);
        call.timeout().timeout(UNREGISTER_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        executor.execute(call, result -> finishUnregister(done));
    }

    private void finishUnregister(Runnable done) {
        settings.setInstallationId(null);
        push.unregister();
        done.run();
    }
}
