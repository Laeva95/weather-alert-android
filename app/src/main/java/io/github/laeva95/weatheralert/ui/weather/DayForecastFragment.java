package io.github.laeva95.weatheralert.ui.weather;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.databinding.FragmentDayForecastBinding;
import io.github.laeva95.weatheralert.ui.LoadState;

import java.time.LocalDate;

/** 하루치 예보: 요약 카드 + 시간별 목록. WeatherFragment의 ViewPager2 안에 들어간다. */
public class DayForecastFragment extends Fragment {

    private static final String ARG_DATE = "date";

    private FragmentDayForecastBinding binding;

    /** Fragment는 시스템이 다시 만들 수 있어 생성자 대신 arguments로 값을 넘긴다. */
    static DayForecastFragment newInstance(@NonNull LocalDate date) {
        Bundle arguments = new Bundle();
        arguments.putLong(ARG_DATE, date.toEpochDay());
        DayForecastFragment fragment = new DayForecastFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDayForecastBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        WeatherViewModel viewModel = WeatherFragment.viewModelOf(requireParentFragment());
        LocalDate date = LocalDate.ofEpochDay(requireArguments().getLong(ARG_DATE));
        ForecastAdapter adapter = new ForecastAdapter();
        binding.hours.setAdapter(adapter);
        LoadState loadState = new LoadState(binding.state, binding.hours, () -> viewModel.retryForecast(date));

        viewModel.getForecast(date).observe(getViewLifecycleOwner(), result -> {
            loadState.show(result);
            if (result.status == Resource.Status.SUCCESS) {
                adapter.submit(result.data, viewModel.now());
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
