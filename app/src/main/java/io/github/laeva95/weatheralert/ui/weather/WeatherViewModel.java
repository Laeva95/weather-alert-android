package io.github.laeva95.weatheralert.ui.weather;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.location.Coordinates;
import io.github.laeva95.weatheralert.data.location.LocationSource;
import io.github.laeva95.weatheralert.data.location.NearestRegion;
import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.data.repository.WeatherRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 날씨 화면의 상태. 불러오는 순서: 지역 목록 → 볼 수 있는 날짜 → 화면에 보이는 날짜의 예보.
 * 보여 줄 지역의 우선순위: 누른 알림 → 직접 고른 지역 → 현재 위치 → 마지막에 보던 지역.
 * 하루치 화면(DayForecastFragment)들도 이 ViewModel을 함께 쓴다.
 */
public class WeatherViewModel extends ViewModel {

    /** 이보다 오래된 예보는 화면으로 돌아왔을 때 다시 불러온다 (서버의 예보 캐시 시간과 같다). */
    static final Duration STALE_AFTER = Duration.ofMinutes(30);

    /** 앱을 켤 때는 날씨를 빨리 보여 주는 것이 먼저라 잠깐만 기다린다. */
    static final Duration LOCATE_AT_START = Duration.ofSeconds(3);
    /** 버튼을 눌렀을 때는 사용자가 기다리고 있으므로 더 오래 찾는다. */
    static final Duration LOCATE_BY_BUTTON = Duration.ofSeconds(10);

    private final WeatherRepository repository;
    private final LocationSource locationSource;
    private final Clock clock;

    private final MutableLiveData<List<RegionResponse>> regions = new MutableLiveData<>();
    private final MutableLiveData<RegionResponse> selectedRegion = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<LocalDate>>> dates = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> selectedDate = new MutableLiveData<>();
    private final Map<LocalDate, MutableLiveData<Resource<ForecastResponse>>> forecasts = new HashMap<>();

    private final MutableLiveData<WeatherTarget> openedTarget = new MutableLiveData<>();

    /** 알림을 눌러 열어야 하는 지역과 날짜. 열었거나 사용자가 다른 지역을 고르면 null */
    @Nullable
    private WeatherTarget target;
    /** 새로 불러올 때마다 커진다. 지역을 빠르게 바꿨을 때 늦게 도착한 이전 지역의 응답을 버리는 데 쓴다. */
    private int loadId;
    private LocalDateTime loadedAt;

    private final MutableLiveData<Boolean> locating = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> locationMessage = new MutableLiveData<>();
    /** 찾기 시작하거나 그만둘 때마다 커진다. 그만둔 뒤에 도착한 위치를 버리는 데 쓴다. */
    private int locateId;
    /** 현재 위치를 따라갈지. 지역을 직접 고르면 앱을 새로 켜거나 현재 위치 버튼을 누를 때까지 false */
    private boolean followingLocation = true;
    private boolean locationAllowed;
    /** 지역 목록보다 먼저 찾은 위치. 목록이 오면 쓰고 지운다. */
    @Nullable
    private Coordinates foundEarly;

    /** @param clock 서버와 같은 서울 시간대의 시계 */
    public WeatherViewModel(@NonNull WeatherRepository repository, @NonNull LocationSource locationSource,
                            @NonNull Clock clock) {
        this.repository = repository;
        this.locationSource = locationSource;
        this.clock = clock;
        locationAllowed = locationSource.isAllowed();
        if (locationAllowed) {
            locate(LOCATE_AT_START, false);
        }
        loadRegions();
    }

    @NonNull
    public LiveData<List<RegionResponse>> getRegions() {
        return regions;
    }

    @NonNull
    public LiveData<RegionResponse> getSelectedRegion() {
        return selectedRegion;
    }

    /** 볼 수 있는 날짜. 지역 목록을 못 불러온 경우의 오류도 여기로 나오므로 화면 전체의 상태로 쓴다. */
    @NonNull
    public LiveData<Resource<List<LocalDate>>> getDates() {
        return dates;
    }

    @NonNull
    public LiveData<LocalDate> getSelectedDate() {
        return selectedDate;
    }

    /** 하루 예보. 처음 요청할 때 불러오고, 지역이 바뀌면 같은 LiveData에 새 값이 들어온다. */
    @NonNull
    public LiveData<Resource<ForecastResponse>> getForecast(@NonNull LocalDate date) {
        MutableLiveData<Resource<ForecastResponse>> forecast = forecasts.get(date);
        if (forecast == null) {
            forecast = new MutableLiveData<>(Resource.loading());
            forecasts.put(date, forecast);
            // 앱이 복원될 때는 날짜보다 하루치 화면이 먼저 만들어진다. 그때는 날짜가 온 뒤에 불러온다.
            if (isAvailable(date)) {
                loadForecast(date);
            }
        }
        return forecast;
    }

    /** 사용자가 직접 고른 지역. 앱을 새로 켤 때까지는 현재 위치로 바꾸지 않는다. */
    public void selectRegion(@NonNull RegionResponse region) {
        finishTarget();
        stopLocating();
        followingLocation = false;
        showAndRemember(region);
    }

    /** 현재 위치 버튼. 권한이 있을 때 부른다. */
    public void showCurrentLocation() {
        locationAllowed = true;
        followingLocation = true;
        if (!locationSource.isTurnedOn()) {
            locationMessage.setValue(R.string.location_turned_off);
            return;
        }
        locate(LOCATE_BY_BUTTON, true);
        if (regions.getValue() == null && dates.getValue().status == Resource.Status.ERROR) {
            loadRegions();
        }
    }

    /** 화면이 앞으로 나올 때마다 부른다. 방금 위치 권한을 허용했으면 현재 위치로 바꾼다. */
    public void checkLocationAllowed() {
        boolean before = locationAllowed;
        locationAllowed = locationSource.isAllowed();
        if (!before && locationAllowed && followingLocation) {
            locate(LOCATE_BY_BUTTON, false);
        }
    }

    public boolean isLocationAllowed() {
        return locationSource.isAllowed();
    }

    /** 위치를 찾는 중인지 */
    @NonNull
    public LiveData<Boolean> getLocating() {
        return locating;
    }

    /** 버튼을 눌러 위치를 찾은 결과 안내. 보여 준 뒤에는 {@link #onLocationMessageShown()}을 부른다. */
    @NonNull
    public LiveData<Integer> getLocationMessage() {
        return locationMessage;
    }

    public void onLocationMessageShown() {
        locationMessage.setValue(null);
    }

    /**
     * 알림이 알려 준 지역과 날짜를 연다. 평소 보던 지역은 바꾸지 않는다 (저장하지 않음).
     * 같은 알림으로 여러 번 불려도 한 번만 연다.
     */
    public void open(@NonNull WeatherTarget newTarget) {
        if (newTarget == target) {
            return;
        }
        target = newTarget;
        stopLocating();
        if (regions.getValue() != null) {
            showTarget();
        } else if (dates.getValue().status == Resource.Status.ERROR) {
            loadRegions();
        }
        // 지역 목록을 불러오는 중이면 다 온 뒤에 연다
    }

    /** 마지막으로 연 알림. 화면에 보여 줄 준비가 끝났다는 뜻이다. */
    @NonNull
    public LiveData<WeatherTarget> getOpenedTarget() {
        return openedTarget;
    }

    public void selectDate(@NonNull LocalDate date) {
        if (!date.equals(selectedDate.getValue())) {
            selectedDate.setValue(date);
        }
    }

    /** 하루 앞(-1)이나 뒤(+1)로 이동. 범위를 벗어나면 그대로 둔다. */
    public void moveDate(int offset) {
        LocalDate current = selectedDate.getValue();
        if (current == null) {
            return;
        }
        List<LocalDate> available = availableDates();
        int index = available.indexOf(current) + offset;
        if (index >= 0 && index < available.size()) {
            selectDate(available.get(index));
        }
    }

    /** 화면 전체를 불러오지 못했을 때의 "다시 시도" */
    public void retry() {
        if (selectedRegion.getValue() == null) {
            loadRegions();
        } else {
            loadDates();
        }
    }

    public void retryForecast(@NonNull LocalDate date) {
        loadForecast(date);
    }

    /** 화면이 다시 보일 때 부른다. 앱을 켜 둔 채 시간이 지났거나 날짜가 바뀌었으면 새로 불러온다. */
    public void refreshIfStale() {
        if (loadedAt == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.toLocalDate().equals(loadedAt.toLocalDate()) || now.isAfter(loadedAt.plus(STALE_AFTER))) {
            loadDates();
            if (followingLocation && locationSource.isAllowed()) {
                locate(LOCATE_BY_BUTTON, false); // 그사이 다른 곳으로 이동했을 수 있다
            }
        }
    }

    @NonNull
    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private void loadRegions() {
        dates.setValue(Resource.loading());
        repository.getRegions(result -> {
            if (result.status == Resource.Status.ERROR) {
                dates.setValue(Resource.error(result.error));
                return;
            }
            regions.setValue(result.data);
            if (result.data.isEmpty()) {
                dates.setValue(Resource.success(List.of()));
            } else if (target != null) {
                showTarget();
            } else if (!locating.getValue()) {
                showFirstRegion();
            }
            // 위치를 찾는 중이면 찾거나 시간이 다 된 뒤에 보여 준다 (onLocated)
        });
    }

    /** 처음 보여 줄 지역: 현재 위치, 모르면 마지막에 보던 지역 */
    private void showFirstRegion() {
        RegionResponse nearest = foundEarly == null ? null : NearestRegion.find(regions.getValue(), foundEarly);
        foundEarly = null;
        showAndRemember(nearest != null ? nearest : findLastRegion(regions.getValue()));
    }

    /** @param byUser 버튼을 눌렀는지. 그때만 결과를 안내한다. */
    private void locate(Duration timeout, boolean byUser) {
        int id = ++locateId;
        locating.setValue(true);
        locationSource.find(timeout, coordinates -> {
            if (id == locateId) {
                locating.setValue(false);
                onLocated(coordinates, byUser);
            }
        });
    }

    private void stopLocating() {
        locateId++;
        foundEarly = null;
        locating.setValue(false);
    }

    private void onLocated(@Nullable Coordinates coordinates, boolean byUser) {
        if (regions.getValue() == null) {
            foundEarly = coordinates;
            return;
        }
        if (target != null && !byUser) {
            return; // 누른 알림을 아직 여는 중이다 (인터넷 끊김 등)
        }
        RegionResponse nearest = coordinates == null ? null : NearestRegion.find(regions.getValue(), coordinates);
        if (byUser && nearest == null) {
            locationMessage.setValue(coordinates == null ? R.string.location_not_found : R.string.location_no_region);
        } else if (byUser && isSelected(nearest)) {
            locationMessage.setValue(R.string.location_already_shown);
        }
        if (nearest != null) {
            finishTarget();
            showAndRemember(nearest);
        } else if (selectedRegion.getValue() == null && !regions.getValue().isEmpty()) {
            showFirstRegion();
        }
    }

    private void showTarget() {
        RegionResponse region = findRegion(regions.getValue(), target.regionId);
        if (region == null) {
            // 서버에서 없어진 지역이면 알림은 잊고 평소처럼 보여 준다
            finishTarget();
            if (selectedRegion.getValue() == null && !regions.getValue().isEmpty()) {
                showFirstRegion();
            }
        } else if (!isSelected(region)) {
            showRegion(region);
        } else if (availableDates().contains(target.date)) {
            selectDate(target.date);
            finishTarget();
        } else if (dates.getValue().status != Resource.Status.LOADING) {
            loadDates();
        }
    }

    private void finishTarget() {
        if (target != null) {
            WeatherTarget finished = target;
            target = null;
            openedTarget.setValue(finished);
        }
    }

    private boolean isSelected(RegionResponse region) {
        RegionResponse current = selectedRegion.getValue();
        return current != null && current.id == region.id;
    }

    /** 다음에 앱을 켰을 때 위치를 모르면 이 지역을 보여 준다. 새 알림을 등록할 때도 미리 골라 둔다. */
    private void showAndRemember(RegionResponse region) {
        repository.saveLastRegionId(region.id);
        if (!isSelected(region)) {
            showRegion(region);
        }
    }

    private void showRegion(RegionResponse region) {
        selectedRegion.setValue(region);
        loadDates();
    }

    private RegionResponse findLastRegion(List<RegionResponse> list) {
        Long lastId = repository.getLastRegionId();
        RegionResponse last = lastId == null ? null : findRegion(list, lastId);
        return last != null ? last : list.get(0);
    }

    @Nullable
    private static RegionResponse findRegion(List<RegionResponse> list, long id) {
        for (RegionResponse region : list) {
            if (region.id == id) {
                return region;
            }
        }
        return null;
    }

    private void loadDates() {
        int id = ++loadId;
        loadedAt = LocalDateTime.now(clock);
        dates.setValue(Resource.loading());
        forecasts.values().forEach(forecast -> forecast.setValue(Resource.loading()));
        repository.getDates(selectedRegion.getValue().id, result -> {
            if (id != loadId) {
                return;
            }
            if (result.status == Resource.Status.SUCCESS) {
                // 알림이 알려 준 날짜, 없으면 보던 날짜를 쓴다 (지역만 바꿔 비교할 수 있게).
                // 며칠 지난 알림처럼 이제 볼 수 없는 날짜면 첫 날짜(오늘)를 보여 준다.
                LocalDate wanted = target != null ? target.date : selectedDate.getValue();
                if (wanted != null && result.data.contains(wanted)) {
                    selectDate(wanted);
                } else if (!result.data.isEmpty()) {
                    selectedDate.setValue(result.data.get(0));
                }
                forecasts.keySet().retainAll(result.data);
            }
            // 날짜를 알리면 새 하루치 화면이 생겨 스스로 불러온다. 이미 열려 있던 것만 여기서 불러온다.
            List<LocalDate> opened = List.copyOf(forecasts.keySet());
            dates.setValue(result);
            if (result.status == Resource.Status.SUCCESS) {
                opened.forEach(this::loadForecast);
                finishTarget();
            }
        });
    }

    private void loadForecast(LocalDate date) {
        MutableLiveData<Resource<ForecastResponse>> forecast = forecasts.get(date);
        if (forecast == null) {
            return;
        }
        int id = loadId;
        forecast.setValue(Resource.loading());
        repository.getForecast(selectedRegion.getValue().id, date, result -> {
            if (id == loadId) {
                forecast.setValue(result);
            }
        });
    }

    private boolean isAvailable(LocalDate date) {
        return availableDates().contains(date);
    }

    private List<LocalDate> availableDates() {
        Resource<List<LocalDate>> current = dates.getValue();
        return current != null && current.status == Resource.Status.SUCCESS ? current.data : List.of();
    }
}
