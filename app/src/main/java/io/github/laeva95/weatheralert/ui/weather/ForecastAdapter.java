package io.github.laeva95.weatheralert.ui.weather;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.databinding.ItemForecastHourBinding;
import io.github.laeva95.weatheralert.databinding.ItemForecastPastBinding;
import io.github.laeva95.weatheralert.databinding.ItemForecastSummaryBinding;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 하루치 목록: 요약 카드 → (오늘이면) "지난 시간 보기" → 시간별 예보.
 * 지난 시간의 값은 관측값이 아니라 어젯밤 예보라서 접어 둔다.
 */
final class ForecastAdapter extends RecyclerView.Adapter<ForecastAdapter.Holder> {

    private static final int TYPE_SUMMARY = 0;
    private static final int TYPE_PAST = 1;
    private static final int TYPE_HOUR = 2;
    /** 지금 시각이 이 날짜가 아닐 때 */
    private static final int NOT_TODAY = -1;

    private ForecastResponse forecast;
    private List<ForecastResponse.Hour> hours = List.of();
    private int currentHour = NOT_TODAY;
    /** 접어 둔 지난 시간의 수. 0이면 "지난 시간 보기"를 보이지 않는다. */
    private int hiddenCount;

    @SuppressLint("NotifyDataSetChanged") // 예보가 통째로 바뀐다
    void submit(@NonNull ForecastResponse newForecast, @NonNull LocalDateTime now) {
        forecast = newForecast;
        hours = newForecast.hourly;
        currentHour = newForecast.date.equals(now.toLocalDate()) ? now.getHour() : NOT_TODAY;
        hiddenCount = (int) hours.stream().filter(hour -> hour.time.getHour() < currentHour).count();
        notifyDataSetChanged();
    }

    private void showPast() {
        int shown = hiddenCount;
        hiddenCount = 0;
        notifyItemRemoved(1);
        notifyItemRangeInserted(1, shown);
    }

    @Override
    public int getItemCount() {
        if (forecast == null) {
            return 0;
        }
        return firstHourPosition() + hours.size() - hiddenCount;
    }

    private int firstHourPosition() {
        return hiddenCount > 0 ? 2 : 1;
    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0) {
            return TYPE_SUMMARY;
        }
        return position < firstHourPosition() ? TYPE_PAST : TYPE_HOUR;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_SUMMARY:
                return new Holder(ItemForecastSummaryBinding.inflate(inflater, parent, false));
            case TYPE_PAST:
                return new Holder(ItemForecastPastBinding.inflate(inflater, parent, false));
            default:
                return new Holder(ItemForecastHourBinding.inflate(inflater, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        switch (holder.getItemViewType()) {
            case TYPE_SUMMARY:
                bindSummary((ItemForecastSummaryBinding) holder.binding);
                break;
            case TYPE_PAST:
                ((ItemForecastPastBinding) holder.binding).showPast.setOnClickListener(v -> showPast());
                break;
            default:
                bindHour((ItemForecastHourBinding) holder.binding,
                        hours.get(position - firstHourPosition() + hiddenCount));
        }
    }

    private void bindSummary(ItemForecastSummaryBinding view) {
        Resources res = view.getRoot().getResources();
        view.icon.setText(WeatherText.icon(forecast.precipitationType, forecast.sky, null));
        view.condition.setText(WeatherText.condition(forecast.precipitationType, forecast.sky));
        view.temperature.setText(res.getString(R.string.weather_max_min,
                WeatherText.temperature(forecast.maxTemperature), WeatherText.temperature(forecast.minTemperature)));
        view.rainProbability.setText(res.getString(R.string.weather_max_rain_probability,
                WeatherText.percent(forecast.maxPrecipitationProbability)));
        view.baseTime.setText(res.getString(R.string.weather_base_time, forecast.baseDateTime.getMonthValue(),
                forecast.baseDateTime.getDayOfMonth(), forecast.baseDateTime.getHour()));
    }

    private void bindHour(ItemForecastHourBinding view, ForecastResponse.Hour hour) {
        Resources res = view.getRoot().getResources();
        boolean now = hour.time.getHour() == currentHour;
        view.time.setText(now ? res.getString(R.string.hour_now)
                : res.getString(R.string.hour_of_day, hour.time.getHour()));
        view.time.setTypeface(null, now ? Typeface.BOLD : Typeface.NORMAL);
        // 지나간 시간은 흐리게
        view.getRoot().setAlpha(hour.time.getHour() < currentHour ? 0.6f : 1f);
        view.icon.setText(WeatherText.icon(hour.precipitationType, hour.sky, hour.time));
        view.condition.setText(WeatherText.condition(hour.precipitationType, hour.sky));
        view.detail.setText(res.getString(R.string.hour_detail, WeatherText.percent(hour.precipitationProbability),
                WeatherText.percent(hour.humidity),
                hour.windSpeed == null ? WeatherText.NONE : res.getString(R.string.wind_speed, hour.windSpeed)));
        view.temperature.setText(WeatherText.temperature(hour.temperature));
    }

    /** 세 종류의 줄이 모두 binding만 들고 있으면 되므로 하나로 쓴다. */
    static final class Holder extends RecyclerView.ViewHolder {

        final ViewBinding binding;

        Holder(@NonNull ViewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
