package io.github.laeva95.weatheralert.ui.history;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import io.github.laeva95.weatheralert.data.error.ApiError;
import io.github.laeva95.weatheralert.databinding.ItemHistoryFooterBinding;

/** 목록 맨 아래 한 줄: 다음 페이지를 불러오는 중이거나 실패했을 때만 있다. */
final class HistoryFooterAdapter extends RecyclerView.Adapter<HistoryFooterAdapter.Holder> {

    private final Runnable retry;
    private boolean loading;
    @Nullable
    private ApiError error;

    HistoryFooterAdapter(@NonNull Runnable retry) {
        this.retry = retry;
    }

    void show(boolean loading, @Nullable ApiError error) {
        if (this.loading == loading && this.error == error) {
            return;
        }
        int before = getItemCount();
        this.loading = loading;
        this.error = error;
        int after = getItemCount();
        if (before < after) {
            notifyItemInserted(0);
        } else if (before > after) {
            notifyItemRemoved(0);
        } else {
            notifyItemChanged(0);
        }
    }

    @Override
    public int getItemCount() {
        return loading || error != null ? 1 : 0;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryFooterBinding binding =
                ItemHistoryFooterBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        binding.retry.setOnClickListener(v -> retry.run());
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ItemHistoryFooterBinding view = holder.binding;
        view.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        view.message.setVisibility(loading ? View.GONE : View.VISIBLE);
        view.retry.setVisibility(loading ? View.GONE : View.VISIBLE);
        if (error != null) {
            view.message.setText(error.toMessage(view.getRoot().getResources()));
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {

        final ItemHistoryFooterBinding binding;

        Holder(@NonNull ItemHistoryFooterBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
