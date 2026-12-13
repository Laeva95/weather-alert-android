package io.github.laeva95.weatheralert.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.databinding.FragmentLoginBinding;
import io.github.laeva95.weatheralert.ui.FormErrors;
import io.github.laeva95.weatheralert.ui.ViewModels;

import java.util.Map;

public class LoginFragment extends Fragment {

    /** 회원가입 화면이 "가입은 됐으니 로그인해 달라"고 알릴 때 이메일을 담는 이름 */
    static final String KEY_SIGNED_UP_EMAIL = "signedUpEmail";

    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = ViewModels.get(this, requireContext(), LoginViewModel.class,
                app -> new LoginViewModel(app.authRepository));
        NavController navController = NavHostFragment.findNavController(this);
        FormErrors formErrors = new FormErrors(
                Map.of("email", binding.emailLayout, "password", binding.passwordLayout), binding.error);

        binding.login.setOnClickListener(v -> submit());
        binding.password.setOnEditorActionListener((v, actionId, event) -> {
            submit(); // 키보드의 완료 버튼
            return true;
        });
        binding.goSignup.setOnClickListener(v -> navController.navigate(R.id.signupFragment, null,
                new NavOptions.Builder().setLaunchSingleTop(true).build()));

        viewModel.getInputErrors().observe(getViewLifecycleOwner(), formErrors::showInputErrors);
        viewModel.getResult().observe(getViewLifecycleOwner(), result -> {
            formErrors.showResult(result);
            // 성공해도 화면이 바뀔 때까지 버튼을 막아 둔다.
            setBusy(result.status != Resource.Status.ERROR);
        });
        viewModel.isSessionExpired().observe(getViewLifecycleOwner(), expired -> {
            if (expired) {
                showNotice(R.string.error_session_expired);
            }
        });

        SavedStateHandle state = navController.getBackStackEntry(R.id.loginFragment).getSavedStateHandle();
        state.<String>getLiveData(KEY_SIGNED_UP_EMAIL).observe(getViewLifecycleOwner(), email -> {
            showNotice(R.string.notice_signed_up);
            binding.email.setText(email);
        });
    }

    private void submit() {
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.getRoot())
                .hide(WindowInsetsCompat.Type.ime());
        viewModel.login(binding.email.getText().toString(), binding.password.getText().toString());
    }

    private void showNotice(@StringRes int message) {
        binding.notice.setText(message);
        binding.notice.setVisibility(View.VISIBLE);
    }

    private void setBusy(boolean busy) {
        binding.login.setEnabled(!busy);
        binding.goSignup.setEnabled(!busy);
        binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // Fragment는 화면(View)보다 오래 살 수 있어, 사라진 화면을 붙잡지 않게 한다
    }
}
