package io.github.laeva95.weatheralert.ui.history;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;
import io.github.laeva95.weatheralert.databinding.ItemHistoryBinding;
import io.github.laeva95.weatheralert.ui.subscription.SubscriptionText;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 발송 이력 목록 */
final class HistoryAdapter extends ListAdapter<HistoryResponse, HistoryAdapter.Holder> {

    private static final DateTimeFormatter SENT_AT =
            DateTimeFormatter.ofPattern("M월 d일 (E) a h:mm", Locale.KOREAN);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN);

    HistoryAdapter() {
        super(new DiffUtil.ItemCallback<HistoryResponse>() {
            @Override
            public boolean areItemsTheSame(@NonNull HistoryResponse a, @NonNull HistoryResponse b) {
                return a.id == b.id;
            }

            /** 이력은 만들어진 뒤에 바뀌지 않으므로 id가 같으면 내용도 같다. */
            @Override
            public boolean areContentsTheSame(@NonNull HistoryResponse a, @NonNull HistoryResponse b) {
                return true;
            }
        });
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        HistoryResponse history = getItem(position);
        ItemHistoryBinding view = holder.binding;
        Resources res = view.getRoot().getResources();

        view.sentAt.setText(SENT_AT.format(history.sentAt));
        view.result.setText(history.success ? R.string.history_success : R.string.history_failure);
        view.result.setTextColor(MaterialColors.getColor(view.result, history.success
                ? androidx.appcompat.R.attr.colorPrimary : androidx.appcompat.R.attr.colorError));
        view.region.setText(history.regionName);
        view.detail.setText(detail(res, history));
        view.message.setText(history.message);
        view.failReason.setVisibility(history.failReason == null ? View.GONE : View.VISIBLE);
        view.failReason.setText(res.getString(R.string.history_fail_reason, history.failReason));
    }

    /** "12월 14일 예보 · 이메일 · 2건 묶음" */
    private static String detail(Resources res, HistoryResponse history) {
        List<String> texts = new ArrayList<>();
        if (history.forecastDate != null) {
            texts.add(res.getString(R.string.history_forecast_date, DATE.format(history.forecastDate)));
        }
        texts.add(res.getString(SubscriptionText.channel(history.channel)));
        if (history.bundleSize > 1) {
            texts.add(res.getString(R.string.history_bundle, history.bundleSize));
        }
        if (history.test) {
            texts.add(res.getString(R.string.history_test));
        }
        return String.join(" · ", texts);
    }

    static final class Holder extends RecyclerView.ViewHolder {

        final ItemHistoryBinding binding;

        Holder(@NonNull ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
