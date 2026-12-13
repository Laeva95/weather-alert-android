package io.github.laeva95.weatheralert;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import io.github.laeva95.weatheralert.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    /** 거부해도 앱은 켜진다. 대신 debug에서 PC 서버 연결이 시간 초과로 실패한다. */
    private final ActivityResultLauncher<String> localNetworkPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1단계 확인용: 빌드 종류에 맞는 서버 주소가 들어갔는지 보여 준다.
        binding.serverAddress.setText(getString(R.string.server_address, BuildConfig.BASE_URL));

        if (savedInstanceState == null) {
            requestLocalNetworkPermissionForDebug();
        }
    }

    /** debug에서만: Android 17부터 에뮬레이터 → 내 PC(10.0.2.2) 연결에 필요한 권한을 요청한다. */
    private void requestLocalNetworkPermissionForDebug() {
        if (!BuildConfig.DEBUG || Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN) {
            return;
        }
        String permission = Manifest.permission.ACCESS_LOCAL_NETWORK;
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(permission);
        }
    }
}
