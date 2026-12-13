package io.github.laeva95.weatheralert.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import io.github.laeva95.weatheralert.databinding.FragmentPlaceholderBinding;

/** 5~6단계에서 실제 화면으로 바뀔 때까지 탭을 채우는 임시 화면. 문구는 nav_graph.xml에서 받는다. */
public class PlaceholderFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        FragmentPlaceholderBinding binding = FragmentPlaceholderBinding.inflate(inflater, container, false);
        binding.message.setText(requireArguments().getInt("message"));
        return binding.getRoot();
    }
}
