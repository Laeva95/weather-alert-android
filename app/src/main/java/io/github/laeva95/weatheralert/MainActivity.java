package io.github.laeva95.weatheralert;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.databinding.ActivityMainBinding;
import io.github.laeva95.weatheralert.ui.ViewModels;
import io.github.laeva95.weatheralert.ui.weather.WeatherTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * 앱의 유일한 Activity. 상단바와 하단 탭을 들고 있고, 가운데 화면(Fragment)만 바뀐다.
 * 로그인 상태를 지켜보다가 로그인 화면 묶음과 메인 화면 묶음을 바꿔 준다.
 * 그래서 각 화면은 로그인/로그아웃 뒤에 어디로 갈지 신경 쓰지 않아도 된다.
 */
public class MainActivity extends AppCompatActivity {

    /**
     * 권한을 묻는 창. 거부해도 앱은 그대로 쓸 수 있다.
     * 알림을 거부하면 푸시가 보이지 않고, 위치를 거부하면 마지막에 보던 지역으로 시작하고, 로컬 네트워크(debug만)를 거부하면 PC 서버 연결이 시간 초과로 실패한다.
     */
    private final ActivityResultLauncher<String[]> permissions =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), granted -> { });

    private ActivityMainBinding binding;
    private NavController navController;
    private MainViewModel viewModel;
    /** 지금 보여 주는 화면 묶음 (graph_auth 또는 graph_main). 0이면 아직 정하지 않음 */
    @IdRes
    private int currentGraph;

    /** 화면들도 같은 ViewModel을 쓰도록 만드는 방법을 한 곳에 둔다. */
    @NonNull
    public static MainViewModel viewModelOf(@NonNull FragmentActivity activity) {
        return ViewModels.get(activity, activity, MainViewModel.class,
                container -> new MainViewModel(container.authRepository, container.deviceRepository));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyInsets();

        viewModel = viewModelOf(this);
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.navHost);
        navController = navHost.getNavController();

        // 화면이 그려지기 전에 시작 화면을 정해야 로그인 화면이 잠깐 보였다 사라지지 않는다.
        showScreensFor(viewModel.getSessionState().getValue());
        setUpBars();
        viewModel.getSessionState().observe(this, state -> {
            showScreensFor(state);
            requestPermissionsFor(state);
        });

        // 화면이 다시 만들어졌거나 최근 앱 목록에서 열었을 때는, 예전에 누른 알림이 Intent에 남아 있어도 무시한다.
        boolean fromHistory = (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0;
        if (savedInstanceState == null && !fromHistory) {
            openNotification(getIntent());
        }
        viewModel.getWeatherTarget().observe(this, target -> {
            if (target != null && currentGraph == R.id.graph_main && viewModel.takeWeatherTabTurn()) {
                showWeatherTab();
            }
        });
    }

    /** 앱이 켜져 있을 때 알림을 누르면 새로 만들어지지 않고 여기로 온다 (singleTop). */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        openNotification(intent);
    }

    private void openNotification(Intent intent) {
        WeatherTarget target = WeatherTarget.from(intent);
        if (target != null) {
            viewModel.openWeather(target);
        }
    }

    /** 보던 탭을 저장해 두고 날씨 탭으로 간다. 입력하던 화면은 그 탭을 다시 누르면 그대로 나온다. */
    private void showWeatherTab() {
        navController.popBackStack(R.id.weatherFragment, false, true);
    }

    @Override
    protected void onStart() {
        super.onStart();
        viewModel.syncDevice();
    }

    private void showScreensFor(SessionState state) {
        int target = state == SessionState.LOGGED_IN ? R.id.graph_main : R.id.graph_auth;
        if (target == currentGraph) {
            return;
        }
        currentGraph = target;
        // 시작 화면이 다른 새 지도로 바꾸면 이전 화면과 탭에 남은 데이터까지 모두 지워진다.
        // 다른 사람이 로그인했을 때 앞사람의 화면이 보이지 않는다.
        NavGraph graph = navController.getNavInflater().inflate(R.navigation.nav_graph);
        graph.setStartDestination(target);
        navController.setGraph(graph, null);

        // 화면이 다시 만들어질 때는 setGraph가 보던 화면을 복원한다. 그사이 로그인이 풀렸다면 맞는 묶음으로 옮긴다.
        if (!isInside(navController.getCurrentDestination(), target)) {
            navController.navigate(target, null,
                    new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
        }
    }

    private void setUpBars() {
        // 여기 적은 화면에는 뒤로 가기 화살표를 보이지 않는다.
        AppBarConfiguration topLevel = new AppBarConfiguration.Builder(
                R.id.loginFragment, R.id.weatherFragment, R.id.subscriptionsFragment, R.id.historyFragment).build();
        NavigationUI.setupWithNavController(binding.toolbar, navController, topLevel);
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                viewModel.logout();
                return true;
            }
            return false;
        });
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            // 탭에서 더 들어간 화면(알림 등록 등)에서는 하단 탭과 로그아웃을 숨긴다.
            boolean isTab = binding.bottomNav.getMenu().findItem(destination.getId()) != null;
            binding.bottomNav.setVisibility(isTab ? View.VISIBLE : View.GONE);
            binding.toolbar.getMenu().findItem(R.id.action_logout).setVisible(isTab);
            // 로그인 화면은 자체 제목이 있다.
            binding.toolbar.setVisibility(destination.getId() == R.id.loginFragment ? View.GONE : View.VISIBLE);
            ViewCompat.requestApplyInsets(binding.main); // 하단 탭 유무에 따라 아래 여백이 달라진다
        });
    }

    private static boolean isInside(NavDestination destination, @IdRes int graphId) {
        for (NavDestination d = destination; d != null; d = d.getParent()) {
            if (d.getId() == graphId) {
                return true;
            }
        }
        return false;
    }

    /** 상태바, 내비게이션 바, 키보드에 내용이 가리지 않게 여백을 준다. */
    private void applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets keyboard = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            // 하단 탭은 내비게이션 바 여백을 스스로 처리한다.
            int bottomBar = binding.bottomNav.getVisibility() == View.VISIBLE ? 0 : bars.bottom;
            view.setPadding(bars.left, bars.top, bars.right, Math.max(bottomBar, keyboard.bottom));
            return windowInsets;
        });
    }

    /**
     * 앱을 켰을 때와 로그인했을 때 필요한 권한을 묻는다. 권한 창은 한 번에 하나만 열 수 있어서 모아서 요청한다.
     */
    private void requestPermissionsFor(SessionState state) {
        List<String> needed = new ArrayList<>();
        if (viewModel.takeLocalNetworkPermissionTurn()) {
            addLocalNetworkPermissionForDebug(needed);
        }
        // 왜 묻는지 알 수 있도록 로그인한 뒤에 묻는다.
        if (state == SessionState.LOGGED_IN && viewModel.takeUserPermissionsTurn()) {
            addNotificationPermission(needed);
            addIfNotDenied(Manifest.permission.ACCESS_COARSE_LOCATION, needed);
        }
        if (!needed.isEmpty()) {
            permissions.launch(needed.toArray(new String[0]));
        }
    }

    /** debug에서만: Android 17부터 에뮬레이터 → 내 PC(10.0.2.2) 연결에 필요하다. */
    private void addLocalNetworkPermissionForDebug(List<String> needed) {
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
                && !isGranted(Manifest.permission.ACCESS_LOCAL_NETWORK)) {
            needed.add(Manifest.permission.ACCESS_LOCAL_NETWORK);
        }
    }

    /** Android 13부터 알림을 보여 주려면 필요하다. */
    private void addNotificationPermission(List<String> needed) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            addIfNotDenied(Manifest.permission.POST_NOTIFICATIONS, needed);
        }
    }

    /** 이미 거부한 권한은 앱을 켤 때마다 다시 묻지 않는다. */
    private void addIfNotDenied(String permission, List<String> needed) {
        if (!isGranted(permission) && !shouldShowRequestPermissionRationale(permission)) {
            needed.add(permission);
        }
    }

    private boolean isGranted(String permission) {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED;
    }
}
