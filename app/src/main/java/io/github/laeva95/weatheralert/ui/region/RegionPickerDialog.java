package io.github.laeva95.weatheralert.ui.region;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.databinding.DialogRegionPickerBinding;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 시/도 → 시/군/구 순서로 지역을 고르는 창. 날씨 화면과 알림 등록 화면이 함께 쓴다.
 * 지역 목록은 갖고 있지 않고, 창을 연 화면({@link Host})에서 가져온다.
 */
public final class RegionPickerDialog extends DialogFragment {

    /** 이 창을 여는 Fragment가 구현한다. 화면이 회전해 창이 다시 만들어져도 새 화면과 저절로 연결된다. */
    public interface Host {

        @NonNull
        LiveData<List<RegionResponse>> getRegions();

        /** 지금 고른 지역. 목록에 표시하는 데 쓴다. */
        @Nullable
        Long getSelectedRegionId();

        void onRegionPicked(@NonNull RegionResponse region);
    }

    private static final String TAG = "regionPicker";
    private static final String STATE_SIDO = "sido";

    private DialogRegionPickerBinding binding;
    private RegionGroups groups = new RegionGroups(List.of());
    /** 고른 시/도. null이면 시/도를 고르는 단계 */
    @Nullable
    private String sido;

    /** 뒤로 가기: 시/군/구 단계에서는 창을 닫지 않고 시/도 단계로 돌아간다. */
    private final OnBackPressedCallback backToSido = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            show(null);
        }
    };

    /** 지역 목록을 아직 못 불러왔거나 이미 열려 있으면 아무것도 하지 않는다. */
    public static <T extends Fragment & Host> void open(@NonNull T host) {
        List<RegionResponse> regions = host.getRegions().getValue();
        if (regions != null && !regions.isEmpty()
                && host.getChildFragmentManager().findFragmentByTag(TAG) == null) {
            new RegionPickerDialog().showNow(host.getChildFragmentManager(), TAG);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        sido = savedInstanceState == null ? null : savedInstanceState.getString(STATE_SIDO);
        binding = DialogRegionPickerBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_pick_sido)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setNeutralButton(R.string.action_back, null)
                .create();
        dialog.getOnBackPressedDispatcher().addCallback(this, backToSido);
        // 창이 화면에 나온 뒤에 불린다. 앱이 복원될 때는 목록을 불러온 뒤에 채워진다.
        host().getRegions().observe(this, regions -> {
            groups = new RegionGroups(regions);
            show(groups.in(sido).isEmpty() ? null : sido);
        });
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        // 기본 동작은 누르면 창이 닫히는 것이다. 창이 화면에 나온 뒤에만 바꿀 수 있다.
        neutralButton().setOnClickListener(v -> show(null));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SIDO, sido);
    }

    /** @param newSido 시/군/구를 보여 줄 시/도. null이면 시/도 목록을 보여 준다. */
    private void show(@Nullable String newSido) {
        String previous = sido;
        sido = newSido;
        backToSido.setEnabled(newSido != null);
        neutralButton().setVisibility(newSido == null ? View.GONE : View.VISIBLE);
        if (newSido == null) {
            requireDialog().setTitle(R.string.title_pick_sido);
            List<String> sidos = groups.sidos();
            // 시/군/구에서 돌아왔으면 보던 시/도, 처음이면 지금 지역의 시/도를 표시한다
            String current = previous != null ? previous : groups.sidoOf(host().getSelectedRegionId());
            showList(sidos, sidos.indexOf(current), position -> pickSido(sidos.get(position)));
        } else {
            requireDialog().setTitle(newSido);
            List<RegionResponse> regions = groups.in(newSido);
            showList(regions.stream().map(region -> region.sigungu).collect(Collectors.toList()),
                    indexOf(regions, host().getSelectedRegionId()), position -> pick(regions.get(position)));
        }
    }

    private void pickSido(String picked) {
        List<RegionResponse> regions = groups.in(picked);
        if (regions.size() == 1) {
            pick(regions.get(0)); // 세종처럼 한 곳뿐이면 한 번 더 고르게 하지 않는다
        } else {
            show(picked);
        }
    }

    private void pick(RegionResponse region) {
        host().onRegionPicked(region);
        dismiss();
    }

    private interface OnPick {
        void onPick(int position);
    }

    private void showList(List<String> names, int checked, OnPick listener) {
        binding.list.setAdapter(new ArrayAdapter<>(requireContext(), R.layout.item_region, names));
        binding.list.setOnItemClickListener((parent, view, position, id) -> listener.onPick(position));
        if (checked >= 0) {
            binding.list.setItemChecked(checked, true);
            binding.list.setSelection(Math.max(0, checked - 2)); // 고른 항목이 위쪽에 보이게
        }
    }

    private static int indexOf(List<RegionResponse> regions, @Nullable Long id) {
        for (int i = 0; i < regions.size(); i++) {
            if (id != null && regions.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    private View neutralButton() {
        return ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_NEUTRAL);
    }

    private Host host() {
        return (Host) requireParentFragment();
    }
}
