package io.github.laeva95.weatheralert.ui.subscription;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.databinding.ItemSubscriptionBinding;

/** 내 알림 목록. ListAdapter는 이전 목록과 비교해서 바뀐 줄만 다시 그린다. */
final class SubscriptionsAdapter extends ListAdapter<SubscriptionItem, SubscriptionsAdapter.Holder> {

    /** 줄에서 일어난 일을 화면(Fragment)에 알린다. */
    interface Listener {

        void onEdit(long id);

        void onChangeEnabled(long id, boolean enabled);

        void onDelete(@NonNull SubscriptionResponse subscription);
    }

    private final Listener listener;

    SubscriptionsAdapter(@NonNull Listener listener) {
        super(new DiffUtil.ItemCallback<SubscriptionItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull SubscriptionItem a, @NonNull SubscriptionItem b) {
                return a.subscription.id == b.subscription.id;
            }

            @Override
            public boolean areContentsTheSame(@NonNull SubscriptionItem a, @NonNull SubscriptionItem b) {
                return a.busy == b.busy && a.subscription.equals(b.subscription);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemSubscriptionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        SubscriptionItem item = getItem(position);
        SubscriptionResponse subscription = item.subscription;
        ItemSubscriptionBinding view = holder.binding;
        Resources res = view.getRoot().getResources();

        String time = SubscriptionText.time(subscription.notifyTime);
        view.time.setText(time);
        view.region.setText(subscription.regionName);
        view.conditions.setText(SubscriptionText.conditions(res, subscription));
        view.detail.setText(res.getString(R.string.subscription_detail,
                res.getString(SubscriptionText.forecastDay(subscription.notifyTime)),
                res.getString(SubscriptionText.channel(subscription.channel))));
        // 꺼진 알림은 글자를 흐리게
        view.texts.setAlpha(subscription.enabled ? 1f : 0.6f);

        // 화면 읽기 프로그램이 어느 알림의 버튼인지 읽게 한다
        view.enabled.setContentDescription(
                res.getString(R.string.description_enabled, time, subscription.regionName));
        view.delete.setContentDescription(
                res.getString(R.string.description_delete, time, subscription.regionName));

        view.enabled.setChecked(subscription.enabled);
        view.enabled.setEnabled(!item.busy);
        view.delete.setEnabled(!item.busy);
        view.getRoot().setEnabled(!item.busy);

        view.getRoot().setOnClickListener(v -> listener.onEdit(subscription.id));
        // setChecked()로 바꿀 때는 불리지 않고, 사용자가 눌렀을 때만 불린다
        view.enabled.setOnClickListener(v -> listener.onChangeEnabled(subscription.id, view.enabled.isChecked()));
        view.delete.setOnClickListener(v -> listener.onDelete(subscription));
    }

    static final class Holder extends RecyclerView.ViewHolder {

        final ItemSubscriptionBinding binding;

        Holder(@NonNull ItemSubscriptionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
