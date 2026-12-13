package io.github.laeva95.weatheralert.ui.weather;

import android.annotation.SuppressLint;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import java.time.LocalDate;
import java.util.List;

/** ViewPager2에 날짜마다 하루치 화면을 하나씩 넣는다. */
final class DatesAdapter extends FragmentStateAdapter {

    private List<LocalDate> dates = List.of();

    DatesAdapter(@NonNull Fragment parent) {
        super(parent);
    }

    @SuppressLint("NotifyDataSetChanged") // 날짜 목록이 통째로 바뀐다
    void submit(@NonNull List<LocalDate> newDates) {
        if (!dates.equals(newDates)) {
            dates = newDates;
            notifyDataSetChanged();
        }
    }

    LocalDate getDate(int position) {
        return dates.get(position);
    }

    @Override
    public int getItemCount() {
        return dates.size();
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return DayForecastFragment.newInstance(dates.get(position));
    }

    // 순서가 아니라 날짜로 화면을 구분한다. 자정이 지나 목록이 하루 밀려도 같은 날짜의 화면을 다시 쓴다.
    @Override
    public long getItemId(int position) {
        return dates.get(position).toEpochDay();
    }

    @Override
    public boolean containsItem(long itemId) {
        return dates.contains(LocalDate.ofEpochDay(itemId));
    }
}
