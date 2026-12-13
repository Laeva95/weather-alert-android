package io.github.laeva95.weatheralert.data.location;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** 안드로이드에 들어 있는 위치 기능. 시/군/구만 알면 되므로 대략적인 위치만 쓴다. */
public final class AndroidLocationSource implements LocationSource {

    /** 휴대폰이 이 시간 안에 알아 둔 위치가 있으면 새로 찾지 않고 그대로 쓴다. */
    private static final long RECENT_MINUTES = 10;

    private final Context context;
    private final LocationManager manager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public AndroidLocationSource(@NonNull Context context) {
        this.context = context.getApplicationContext();
        this.manager = context.getSystemService(LocationManager.class);
    }

    @Override
    public boolean isAllowed() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public boolean isTurnedOn() {
        return manager != null && LocationManagerCompat.isLocationEnabled(manager);
    }

    @Override
    public void find(@NonNull Duration timeout, @NonNull Callback callback) {
        String provider = isTurnedOn() ? provider() : null;
        if (provider == null || ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            callback.onFound(null);
            return;
        }
        Location last = manager.getLastKnownLocation(provider);
        if (last != null && isRecent(last)) {
            callback.onFound(toCoordinates(last));
            return;
        }
        CancellationSignal cancel = new CancellationSignal();
        // 시간이 다 되면 찾기를 멈춘다. 멈춘 뒤에는 아래의 결과가 오지 않으므로 callback은 한 번만 불린다.
        Runnable giveUp = () -> {
            cancel.cancel();
            callback.onFound(null);
        };
        handler.postDelayed(giveUp, timeout.toMillis());
        LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context),
                location -> {
                    if (!cancel.isCanceled()) {
                        handler.removeCallbacks(giveUp);
                        callback.onFound(location == null ? null : toCoordinates(location));
                    }
                });
    }

    /**
     * 위치를 알아내는 방법. Android 12부터는 여러 방법을 합친 fused를, 그 전에는 와이파이와 기지국을 쓴다.
     * GPS는 정확한 위치 권한이 필요하고 실내에서 느려서 쓰지 않는다.
     */
    @Nullable
    private String provider() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
            return LocationManager.FUSED_PROVIDER;
        }
        return manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null;
    }

    private static boolean isRecent(Location location) {
        long age = SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos();
        return age < TimeUnit.MINUTES.toNanos(RECENT_MINUTES);
    }

    private static Coordinates toCoordinates(Location location) {
        return new Coordinates(location.getLatitude(), location.getLongitude());
    }
}
