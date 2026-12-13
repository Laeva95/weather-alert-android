package io.github.laeva95.weatheralert.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.databinding.FragmentHistoryBinding;
import io.github.laeva95.weatheralert.ui.LoadState;
import io.github.laeva95.weatheralert.ui.ViewModels;

/** 발송 이력 탭: 최신순 목록. 끝까지 내리면 이어서 불러오고, 당기면 새로 고친다. */
public class HistoryFragment extends Fragment {

    /** 끝에서 이만큼 남으면 미리 다음 페이지를 불러온다. */
    private static final int LOAD_MORE_BEFORE = 5;

    private FragmentHistoryBinding binding;
    private HistoryViewModel viewModel;
    private HistoryAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = ViewModels.get(this, requireContext(), HistoryViewModel.class,
                app -> new HistoryViewModel(app.historyRepository));
        adapter = new HistoryAdapter();
        HistoryFooterAdapter footer = new HistoryFooterAdapter(viewModel::retryMore);
        // ConcatAdapter: 목록 두 개를 하나처럼 이어 붙인다 (이력 + 맨 아래 줄)
        binding.list.setAdapter(new ConcatAdapter(adapter, footer));
        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView list, int dx, int dy) {
                // 스크롤을 처리하는 도중에는 목록을 바꿀 수 없어서, 끝난 뒤에 실행한다
                list.post(HistoryFragment.this::loadMoreIfNearEnd);
            }
        });
        LoadState loadState = new LoadState(binding.state, binding.refresh, viewModel::refresh);

        viewModel.getList().observe(getViewLifecycleOwner(), result -> {
            loadState.show(result);
            boolean loaded = result.status == Resource.Status.SUCCESS;
            binding.empty.setVisibility(loaded && result.data.items.isEmpty() ? View.VISIBLE : View.GONE);
            if (loaded) {
                showItems(result.data);
                footer.show(result.data.loadingMore, result.data.moreError);
            }
        });
        // 당겼을 때 나오는 표시는 SwipeRefreshLayout이 스스로 띄운다. 여기서는 끝났을 때 감추기만 해서,
        // 탭을 열 때의 새로 고침은 조용히 지나간다.
        viewModel.getRefreshing().observe(getViewLifecycleOwner(), refreshing -> {
            if (!refreshing) {
                binding.refresh.setRefreshing(false);
            }
        });
        viewModel.getRefreshError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Snackbar.make(binding.getRoot(), error.toMessage(getResources()), Snackbar.LENGTH_LONG).show();
                viewModel.refreshErrorShown();
            }
        });

        binding.refresh.setOnRefreshListener(viewModel::refresh);
        binding.refresh.setColorSchemeColors(
                MaterialColors.getColor(view, androidx.appcompat.R.attr.colorPrimary));
        binding.refresh.setProgressBackgroundColorSchemeColor(
                MaterialColors.getColor(view, com.google.android.material.R.attr.colorSurfaceContainerHigh));
    }

    /** 처음 열 때뿐 아니라 다른 탭에 갔다 왔을 때도 최신 이력을 보여 준다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.refresh();
    }

    private void showItems(HistoryList history) {
        // 맨 위를 보고 있을 때 새 이력이 앞에 붙으면, RecyclerView는 보던 줄을 유지하느라 새 이력을 화면 위에 숨긴다.
        // 이때만 다시 맨 위로 올린다. (목록이 빈 상태는 화면 회전 직후일 수 있으므로 보던 위치를 건드리지 않는다)
        boolean atTop = adapter.getItemCount() > 0 && !binding.list.canScrollVertically(-1);
        adapter.submitList(history.items, () -> {
            if (binding == null) {
                return;
            }
            if (atTop) {
                binding.list.scrollToPosition(0);
            }
            // 새로 고치는 동안 미뤄 둔 다음 페이지가 필요한지 다시 확인한다
            binding.list.post(this::loadMoreIfNearEnd);
        });
    }

    private void loadMoreIfNearEnd() {
        if (binding == null) {
            return;
        }
        LinearLayoutManager layout = (LinearLayoutManager) binding.list.getLayoutManager();
        int last = layout.findLastVisibleItemPosition();
        if (last != RecyclerView.NO_POSITION && last >= adapter.getItemCount() - LOAD_MORE_BEFORE) {
            viewModel.loadMore();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
