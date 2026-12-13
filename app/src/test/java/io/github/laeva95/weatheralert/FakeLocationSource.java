package io.github.laeva95.weatheralert;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.location.Coordinates;
import io.github.laeva95.weatheralert.data.location.LocationSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** 위치 요청을 모아 두기만 한다. 테스트가 원하는 때에 결과를 준다. 처음에는 권한이 없다. */
public class FakeLocationSource implements LocationSource {

    public boolean allowed;
    public boolean turnedOn = true;
    public final List<Callback> requests = new ArrayList<>();

    @Override
    public boolean isAllowed() {
        return allowed;
    }

    @Override
    public boolean isTurnedOn() {
        return turnedOn;
    }

    @Override
    public void find(@NonNull Duration timeout, @NonNull Callback callback) {
        requests.add(callback);
    }

    public void found(double latitude, double longitude) {
        requests.get(requests.size() - 1).onFound(new Coordinates(latitude, longitude));
    }

    public void notFound() {
        requests.get(requests.size() - 1).onFound(null);
    }
}
