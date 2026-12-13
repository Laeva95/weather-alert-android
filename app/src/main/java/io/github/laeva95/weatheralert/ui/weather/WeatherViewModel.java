package io.github.laeva95.weatheralert.ui.weather;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.Resource;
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
 * 하루치 화면(DayForecastFragment)들도 이 ViewModel을 함께 쓴다.
 */
public class WeatherViewModel extends ViewModel {

    /** 이보다 오래된 예보는 화면으로 돌아왔을 때 다시 불러온다 (서버의 예보 캐시 시간과 같다). */
    static final Duration STALE_AFTER = Duration.ofMinutes(30);

    private final WeatherRepository repository;
    private final Clock clock;

    private final MutableLiveData<List<RegionResponse>> regions = new MutableLiveData<>();
    private final MutableLiveData<RegionResponse> selectedRegion = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<LocalDate>>> dates = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> selectedDate = new MutableLiveData<>();
    private final Map<LocalDate, MutableLiveData<Resource<ForecastResponse>>> forecasts = new HashMap<>();

    /** 새로 불러올 때마다 커진다. 지역을 빠르게 바꿨을 때 늦게 도착한 이전 지역의 응답을 버리는 데 쓴다. */
    private int loadId;
    private LocalDateTime loadedAt;

    /** @param clock 서버와 같은 서울 시간대의 시계 */
    public WeatherViewModel(@NonNull WeatherRepository repository, @NonNull Clock clock) {
        this.repository = repository;
        this.clock = clock;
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

    public void selectRegion(@NonNull RegionResponse region) {
        RegionResponse current = selectedRegion.getValue();
        if (current != null && current.id == region.id) {
            return;
        }
        selectedRegion.setValue(region);
        repository.saveLastRegionId(region.id);
        loadDates();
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
            } else {
                selectRegion(findLastRegion(result.data));
            }
        });
    }

    private RegionResponse findLastRegion(List<RegionResponse> list) {
        Long lastId = repository.getLastRegionId();
        for (RegionResponse region : list) {
            if (lastId != null && region.id == lastId) {
                return region;
            }
        }
        return list.get(0);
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
                // 보던 날짜가 아직 있으면 유지한다 (지역만 바꿔 비교할 수 있게)
                LocalDate current = selectedDate.getValue();
                if (!result.data.isEmpty() && (current == null || !result.data.contains(current))) {
                    selectedDate.setValue(result.data.get(0));
                }
                forecasts.keySet().retainAll(result.data);
            }
            // 날짜를 알리면 새 하루치 화면이 생겨 스스로 불러온다. 이미 열려 있던 것만 여기서 불러온다.
            List<LocalDate> opened = List.copyOf(forecasts.keySet());
            dates.setValue(result);
            if (result.status == Resource.Status.SUCCESS) {
                opened.forEach(this::loadForecast);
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
