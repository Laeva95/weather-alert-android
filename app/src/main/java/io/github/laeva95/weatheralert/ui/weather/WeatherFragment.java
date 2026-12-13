package io.github.laeva95.weatheralert.ui.weather;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.snackbar.Snackbar;

import io.github.laeva95.weatheralert.MainActivity;
import io.github.laeva95.weatheralert.MainViewModel;
import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.databinding.FragmentWeatherBinding;
import io.github.laeva95.weatheralert.ui.LoadState;
import io.github.laeva95.weatheralert.ui.ViewModels;
import io.github.laeva95.weatheralert.ui.region.RegionPickerDialog;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** 날씨 탭: 위에서 지역을 고르고, 좌우로 밀거나 화살표를 눌러 날짜를 바꾼다. */
public class WeatherFragment extends Fragment implements RegionPickerDialog.Host {

    private FragmentWeatherBinding binding;
    private WeatherViewModel viewModel;

    /** 현재 위치 버튼을 눌렀는데 권한이 없을 때 묻는다. 이미 여러 번 거부했으면 창이 뜨지 않고 곧바로 거부로 온다. */
    private final ActivityResultLauncher<String> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    viewModel.showCurrentLocation();
                } else {
                    showLocationNotAllowed();
                }
            });

    /** 하루치 화면들도 같은 ViewModel을 쓰도록 만드는 방법을 한 곳에 둔다. */
    static WeatherViewModel viewModelOf(@NonNull Fragment weatherFragment) {
        return ViewModels.get(weatherFragment, weatherFragment.requireContext(), WeatherViewModel.class,
                app -> new WeatherViewModel(app.weatherRepository, app.locationSource,
                        Clock.system(ZoneId.of("Asia/Seoul"))));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWeatherBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = viewModelOf(this);
        setUpRegion();
        setUpLocation();
        setUpDates();
        setUpNotification();
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.refreshIfStale();
    }

    /** 권한 창이 닫히거나 설정에서 돌아왔을 때도 불린다. */
    @Override
    public void onResume() {
        super.onResume();
        viewModel.checkLocationAllowed();
    }

    private void setUpRegion() {
        binding.region.setOnClickListener(v -> RegionPickerDialog.open(this));
        viewModel.getSelectedRegion().observe(getViewLifecycleOwner(), (RegionResponse region) ->
                binding.region.setText(region.fullName));
    }

    private void setUpLocation() {
        binding.currentLocation.setOnClickListener(v -> {
            if (viewModel.isLocationAllowed()) {
                viewModel.showCurrentLocation();
            } else {
                locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
            }
        });
        viewModel.getLocating().observe(getViewLifecycleOwner(), locating ->
                binding.currentLocation.setEnabled(!locating));
        viewModel.getLocationMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                viewModel.onLocationMessageShown();
            }
        });
    }

    private void showLocationNotAllowed() {
        Snackbar.make(requireView(), R.string.location_not_allowed, Snackbar.LENGTH_LONG)
                .setAction(R.string.action_open_settings, v -> startActivity(
                        new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", requireContext().getPackageName(), null))))
                .show();
    }

    @NonNull
    @Override
    public LiveData<List<RegionResponse>> getRegions() {
        return viewModel.getRegions();
    }

    @Nullable
    @Override
    public Long getSelectedRegionId() {
        RegionResponse region = viewModel.getSelectedRegion().getValue();
        return region == null ? null : region.id;
    }

    @Override
    public void onRegionPicked(@NonNull RegionResponse region) {
        viewModel.selectRegion(region);
    }

    private void setUpDates() {
        DatesAdapter adapter = new DatesAdapter(this);
        binding.pager.setAdapter(adapter);
        LoadState loadState = new LoadState(binding.state, binding.pager, viewModel::retry);

        viewModel.getDates().observe(getViewLifecycleOwner(), result -> {
            loadState.show(result);
            boolean loaded = result.status == Resource.Status.SUCCESS;
            binding.dateBar.setVisibility(loaded && !result.data.isEmpty() ? View.VISIBLE : View.INVISIBLE);
            if (loaded) {
                adapter.submit(result.data);
                showDate(viewModel.getSelectedDate().getValue(), result.data, false);
            }
        });
        viewModel.getSelectedDate().observe(getViewLifecycleOwner(), date -> {
            Resource<List<LocalDate>> dates = viewModel.getDates().getValue();
            if (dates != null && dates.status == Resource.Status.SUCCESS) {
                showDate(date, dates.data, true);
            }
        });

        // 손으로 밀어 넘긴 경우. 여기서 날짜를 바꾸면 위의 observe가 제목과 화살표를 고친다.
        binding.pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                viewModel.selectDate(adapter.getDate(position));
            }
        });
        binding.previousDate.setOnClickListener(v -> viewModel.moveDate(-1));
        binding.nextDate.setOnClickListener(v -> viewModel.moveDate(1));
    }

    /** 알림을 눌러 들어왔으면 그 지역과 날짜를 연다. */
    private void setUpNotification() {
        MainViewModel main = MainActivity.viewModelOf(requireActivity());
        main.getWeatherTarget().observe(getViewLifecycleOwner(), target -> {
            if (target != null) {
                viewModel.open(target);
            }
        });
        // 날짜까지 받아야 다 연 것이다. 그 전에 로그인이 풀리면 값이 남아 있어 다시 로그인한 뒤에 열린다.
        viewModel.getOpenedTarget().observe(getViewLifecycleOwner(), main::onWeatherShown);
    }

    private void showDate(@Nullable LocalDate date, List<LocalDate> dates, boolean animate) {
        // List.of()는 null을 찾으면 예외를 던지므로 먼저 확인한다
        int index = date == null ? -1 : dates.indexOf(date);
        if (index < 0) {
            return;
        }
        if (binding.pager.getCurrentItem() != index) {
            binding.pager.setCurrentItem(index, animate);
        }
        int relative = WeatherText.relativeDay(date, viewModel.now().toLocalDate());
        binding.date.setText(relative == 0
                ? WeatherText.date(date)
                : getString(R.string.date_with_relative, getString(relative), WeatherText.date(date)));
        binding.previousDate.setEnabled(index > 0);
        binding.nextDate.setEnabled(index < dates.size() - 1);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
