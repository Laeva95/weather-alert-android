package io.github.laeva95.weatheralert.ui.subscription;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.databinding.FragmentSubscriptionsBinding;
import io.github.laeva95.weatheralert.ui.LoadState;
import io.github.laeva95.weatheralert.ui.ViewModels;

/** 내 알림 탭: 켜기/끄기, 삭제, 등록과 수정으로 이동 */
public class SubscriptionsFragment extends Fragment implements SubscriptionsAdapter.Listener {

    private FragmentSubscriptionsBinding binding;
    private SubscriptionsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSubscriptionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = ViewModels.get(this, requireContext(), SubscriptionsViewModel.class,
                app -> new SubscriptionsViewModel(app.subscriptionRepository));
        SubscriptionsAdapter adapter = new SubscriptionsAdapter(this);
        binding.list.setAdapter(adapter);
        // 켜고 끌 때 줄 전체가 깜빡이지 않게 한다
        ((SimpleItemAnimator) binding.list.getItemAnimator()).setSupportsChangeAnimations(false);
        LoadState loadState = new LoadState(binding.state, binding.list, viewModel::load);

        viewModel.getItems().observe(getViewLifecycleOwner(), result -> {
            loadState.show(result);
            boolean loaded = result.status == Resource.Status.SUCCESS;
            binding.empty.setVisibility(loaded && result.data.isEmpty() ? View.VISIBLE : View.GONE);
            if (loaded) {
                adapter.submitList(result.data);
            }
        });
        viewModel.getActionError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Snackbar.make(binding.getRoot(), error.toMessage(getResources()), Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.add).show();
                viewModel.actionErrorShown();
            }
        });
        binding.add.setOnClickListener(v -> openForm(SubscriptionFormViewModel.NEW));
    }

    /** 처음 열 때뿐 아니라 등록/수정하고 돌아왔을 때도 최신 목록을 보여 준다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    @Override
    public void onEdit(long id) {
        openForm(id);
    }

    @Override
    public void onChangeEnabled(long id, boolean enabled) {
        viewModel.changeEnabled(id, enabled);
    }

    @Override
    public void onDelete(@NonNull SubscriptionResponse subscription) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_subscription_title)
                .setMessage(getString(R.string.delete_subscription_message,
                        SubscriptionText.time(subscription.notifyTime), subscription.regionName))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> viewModel.delete(subscription.id))
                .show();
    }

    private void openForm(long id) {
        NavController navController = NavHostFragment.findNavController(this);
        // 빠르게 두 번 누르면 화면이 두 개 쌓이므로, 아직 이 화면일 때만 이동한다
        if (navController.getCurrentDestination().getId() == R.id.subscriptionsFragment) {
            navController.navigate(R.id.subscriptionFormFragment, SubscriptionFormFragment.arguments(id));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
