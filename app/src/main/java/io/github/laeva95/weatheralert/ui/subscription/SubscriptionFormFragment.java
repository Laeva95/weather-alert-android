package io.github.laeva95.weatheralert.ui.subscription;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.databinding.FragmentSubscriptionFormBinding;
import io.github.laeva95.weatheralert.push.PushNotifications;
import io.github.laeva95.weatheralert.ui.FormErrors;
import io.github.laeva95.weatheralert.ui.LoadState;
import io.github.laeva95.weatheralert.ui.ViewModels;
import io.github.laeva95.weatheralert.ui.region.RegionPickerDialog;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** 알림 등록과 수정. 같은 화면을 쓰고, 알림 id가 있으면 수정이다. */
public class SubscriptionFormFragment extends Fragment implements RegionPickerDialog.Host {

    private static final String ARG_ID = "subscriptionId";
    /** 상단바 제목. nav_graph.xml의 label="{title}"에 들어간다. */
    private static final String ARG_TITLE = "title";
    private static final String TIME_PICKER = "timePicker";

    private FragmentSubscriptionFormBinding binding;
    private SubscriptionFormViewModel viewModel;

    static Bundle arguments(long subscriptionId) {
        Bundle arguments = new Bundle();
        arguments.putLong(ARG_ID, subscriptionId);
        arguments.putInt(ARG_TITLE, subscriptionId == SubscriptionFormViewModel.NEW
                ? R.string.title_subscription_new : R.string.title_subscription_edit);
        return arguments;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSubscriptionFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        long id = requireArguments().getLong(ARG_ID);
        viewModel = ViewModels.get(this, requireContext(), SubscriptionFormViewModel.class,
                app -> new SubscriptionFormViewModel(id, app.subscriptionRepository, app.weatherRepository,
                        app.memberRepository));
        setUpInputs();
        setUpVerification();
        setUpSave();
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.refreshVerification();
        showPushBlocked(); // 설정에서 알림을 켜고 돌아왔을 수 있다
    }

    /** 화면이 회전하기 직전에도 불린다. 입력 중이던 글자를 ViewModel에 남긴다. */
    @Override
    public void onStop() {
        super.onStop();
        readTexts();
    }

    private void setUpInputs() {
        LoadState loadState = new LoadState(binding.state, binding.form, viewModel::load);
        binding.region.setOnClickListener(v -> RegionPickerDialog.open(this));
        viewModel.getInput().observe(getViewLifecycleOwner(), result -> {
            loadState.show(result);
            if (result.status == Resource.Status.SUCCESS) {
                fill(result.data);
            }
        });
        binding.channels.setOnCheckedChangeListener((group, checkedId) -> {
            SubscriptionInput input = input();
            if (input != null && checkedId != View.NO_ID) {
                input.channel = channelOf(checkedId);
                showPushBlocked();
            }
        });
        binding.openNotificationSettings.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())));
        binding.time.setOnClickListener(v -> showTimePicker());
        // 시각 선택 창이 열린 채로 회전하면 창은 남지만 연결은 끊기므로 다시 연결한다
        MaterialTimePicker opened = (MaterialTimePicker) getChildFragmentManager().findFragmentByTag(TIME_PICKER);
        if (opened != null) {
            listenTo(opened);
        }
    }

    private void fill(SubscriptionInput input) {
        for (RegionResponse region : viewModel.getRegions().getValue()) {
            if (input.regionId != null && region.id == input.regionId) {
                binding.region.setText(region.fullName);
            }
        }
        showTime(input.notifyTime);
        binding.rainProbability.setText(input.rainProbability);
        binding.minTemp.setText(input.minTemp);
        binding.maxTemp.setText(input.maxTemp);
        binding.channelPush.setChecked(input.channel == NotificationChannel.PUSH);
        binding.channelEmail.setChecked(input.channel == NotificationChannel.EMAIL);
        binding.channelLog.setChecked(input.channel == NotificationChannel.LOG);
    }

    @NonNull
    @Override
    public LiveData<List<RegionResponse>> getRegions() {
        return viewModel.getRegions();
    }

    @Nullable
    @Override
    public Long getSelectedRegionId() {
        SubscriptionInput input = input();
        return input == null ? null : input.regionId;
    }

    @Override
    public void onRegionPicked(@NonNull RegionResponse region) {
        SubscriptionInput input = input();
        if (input != null) {
            input.regionId = region.id;
            binding.region.setText(region.fullName);
        }
    }

    private static NotificationChannel channelOf(@IdRes int checkedId) {
        if (checkedId == R.id.channelPush) {
            return NotificationChannel.PUSH;
        }
        return checkedId == R.id.channelEmail ? NotificationChannel.EMAIL : NotificationChannel.LOG;
    }

    /** 알림이 꺼져 있으면 서버는 보내기에 성공해도 휴대폰에는 보이지 않는다. 저장은 막지 않고 알려만 준다. */
    private void showPushBlocked() {
        SubscriptionInput input = input();
        boolean blocked = input != null && input.channel == NotificationChannel.PUSH
                && !PushNotifications.areVisible(requireContext());
        binding.pushBlocked.setVisibility(blocked ? View.VISIBLE : View.GONE);
    }

    private void showTime(LocalTime time) {
        binding.time.setText(SubscriptionText.time(time));
        binding.timeLayout.setHelperText(getString(R.string.helper_forecast_day,
                getString(SubscriptionText.forecastDay(time))));
    }

    private void showTimePicker() {
        SubscriptionInput input = input();
        if (input == null || getChildFragmentManager().findFragmentByTag(TIME_PICKER) != null) {
            return;
        }
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTitleText(R.string.label_notify_time)
                .setTimeFormat(DateFormat.is24HourFormat(requireContext())
                        ? TimeFormat.CLOCK_24H : TimeFormat.CLOCK_12H)
                .setPositiveButtonText(R.string.action_confirm)
                .setNegativeButtonText(R.string.action_cancel)
                .setHour(input.notifyTime.getHour())
                .setMinute(input.notifyTime.getMinute())
                .build();
        listenTo(picker);
        picker.show(getChildFragmentManager(), TIME_PICKER);
    }

    private void listenTo(MaterialTimePicker picker) {
        picker.addOnPositiveButtonClickListener(v -> {
            input().notifyTime = LocalTime.of(picker.getHour(), picker.getMinute());
            showTime(input().notifyTime);
        });
    }

    private void setUpVerification() {
        viewModel.getMember().observe(getViewLifecycleOwner(), (MemberResponse member) -> {
            binding.channelEmail.setEnabled(member.emailVerified);
            binding.verification.setVisibility(member.emailVerified ? View.GONE : View.VISIBLE);
            binding.verificationMessage.setText(getString(R.string.verification_needed, member.email));
        });
        viewModel.getVerificationEmail().observe(getViewLifecycleOwner(), result -> {
            binding.sendVerification.setEnabled(result.status != Resource.Status.LOADING);
            binding.verificationResult.setVisibility(
                    result.status == Resource.Status.LOADING ? View.GONE : View.VISIBLE);
            binding.verificationResult.setText(result.error == null
                    ? getString(R.string.verification_sent) : result.error.toMessage(getResources()));
        });
        binding.sendVerification.setOnClickListener(v -> viewModel.sendVerificationEmail());
    }

    private void setUpSave() {
        FormErrors formErrors = new FormErrors(Map.of(
                "regionId", binding.regionLayout,
                "notifyTime", binding.timeLayout,
                "rainProbabilityThreshold", binding.rainProbabilityLayout,
                "minTempBelow", binding.minTempLayout,
                "maxTempAbove", binding.maxTempLayout), binding.error);
        viewModel.getInputErrors().observe(getViewLifecycleOwner(), errors -> {
            formErrors.showInputErrors(errors);
            binding.editExisting.setVisibility(View.GONE);
        });
        viewModel.getResult().observe(getViewLifecycleOwner(), (Resource<SubscriptionResponse> result) -> {
            formErrors.showResult(result);
            boolean busy = result.status != Resource.Status.ERROR;
            binding.save.setEnabled(!busy);
            binding.saving.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
            showEditExisting(result);
            if (result.status == Resource.Status.SUCCESS) {
                NavHostFragment.findNavController(this).popBackStack(R.id.subscriptionsFragment, false);
            }
        });
        binding.save.setOnClickListener(v -> {
            WindowCompat.getInsetsController(requireActivity().getWindow(), binding.getRoot())
                    .hide(WindowInsetsCompat.Type.ime());
            readTexts();
            viewModel.save();
        });
    }

    /** 같은 지역·시각·방법의 알림이 이미 있으면 그 알림의 수정 화면으로 바로 갈 수 있게 한다. */
    private void showEditExisting(Resource<?> result) {
        boolean duplicate = result.error != null && result.error.code == ErrorCode.DUPLICATE_SUBSCRIPTION
                && result.error.existingSubscriptionId != null;
        binding.editExisting.setVisibility(duplicate ? View.VISIBLE : View.GONE);
        if (duplicate) {
            long existingId = result.error.existingSubscriptionId;
            binding.editExisting.setOnClickListener(v -> {
                NavController navController = NavHostFragment.findNavController(this);
                // 지금 화면을 닫고 연다. 뒤로 가면 목록이 나온다.
                navController.navigate(R.id.subscriptionFormFragment, arguments(existingId),
                        new NavOptions.Builder().setPopUpTo(R.id.subscriptionsFragment, false).build());
            });
        }
    }

    private void readTexts() {
        SubscriptionInput input = input();
        if (input != null) {
            input.rainProbability = binding.rainProbability.getText().toString().trim();
            input.minTemp = binding.minTemp.getText().toString().trim();
            input.maxTemp = binding.maxTemp.getText().toString().trim();
        }
    }

    /** 입력 중인 값. 아직 불러오는 중이면 null */
    @Nullable
    private SubscriptionInput input() {
        Resource<SubscriptionInput> current = viewModel.getInput().getValue();
        return current == null ? null : current.data;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
