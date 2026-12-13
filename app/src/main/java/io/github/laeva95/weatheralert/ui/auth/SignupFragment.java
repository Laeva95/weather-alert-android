package io.github.laeva95.weatheralert.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.databinding.FragmentSignupBinding;
import io.github.laeva95.weatheralert.ui.FormErrors;
import io.github.laeva95.weatheralert.ui.ViewModels;

import java.util.Map;

public class SignupFragment extends Fragment {

    private FragmentSignupBinding binding;
    private SignupViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSignupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = ViewModels.get(this, requireContext(), SignupViewModel.class,
                app -> new SignupViewModel(app.authRepository));
        FormErrors formErrors = new FormErrors(Map.of(
                "email", binding.emailLayout,
                "password", binding.passwordLayout,
                "passwordConfirm", binding.passwordConfirmLayout,
                "nickname", binding.nicknameLayout), binding.error);

        binding.signup.setOnClickListener(v -> submit());
        binding.nickname.setOnEditorActionListener((v, actionId, event) -> {
            submit();
            return true;
        });

        viewModel.getInputErrors().observe(getViewLifecycleOwner(), formErrors::showInputErrors);
        viewModel.getResult().observe(getViewLifecycleOwner(), result -> {
            formErrors.showResult(result);
            setBusy(result.status != Resource.Status.ERROR);
            if (result.status == Resource.Status.SUCCESS && !result.data) {
                returnToLogin();
            }
        });
    }

    private void submit() {
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.getRoot())
                .hide(WindowInsetsCompat.Type.ime());
        viewModel.signup(binding.email.getText().toString(), binding.password.getText().toString(),
                binding.passwordConfirm.getText().toString(), binding.nickname.getText().toString());
    }

    /** 가입은 됐지만 자동 로그인에 실패한 경우: 이메일을 채운 로그인 화면으로 돌아간다. */
    private void returnToLogin() {
        NavController navController = NavHostFragment.findNavController(this);
        navController.getBackStackEntry(R.id.loginFragment).getSavedStateHandle()
                .set(LoginFragment.KEY_SIGNED_UP_EMAIL, binding.email.getText().toString().trim());
        navController.popBackStack(R.id.loginFragment, false);
    }

    private void setBusy(boolean busy) {
        binding.signup.setEnabled(!busy);
        binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
