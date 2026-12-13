package io.github.laeva95.weatheralert;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isSelected;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertNull;

import android.Manifest;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import io.github.laeva95.weatheralert.data.auth.SessionManager;
import io.github.laeva95.weatheralert.data.auth.SessionTestAccess;
import io.github.laeva95.weatheralert.data.auth.TokenPair;
import io.github.laeva95.weatheralert.data.auth.TokenStorage;
import io.github.laeva95.weatheralert.data.location.LocationSource;
import io.github.laeva95.weatheralert.data.repository.SettingsStorage;
import io.github.laeva95.weatheralert.push.PushRegistration;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Duration;

/** 로그인 상태에 따라 화면이 바뀌고, 화면이 다시 만들어져도 유지되는지 확인한다. 서버는 필요 없다. */
@RunWith(AndroidJUnit4.class)
public class ScreenSwitchTest {

    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private AppContainer originalContainer;
    private SessionManager session;
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        instrumentation.getUiAutomation().grantRuntimePermission(
                instrumentation.getTargetContext().getPackageName(), Manifest.permission.ACCESS_COARSE_LOCATION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // 로그인하면 묻는 권한도 마찬가지
            instrumentation.getUiAutomation().grantRuntimePermission(
                    instrumentation.getTargetContext().getPackageName(), Manifest.permission.POST_NOTIFICATIONS);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            // 권한 창이 화면을 가리지 않게 미리 허용한다.
            instrumentation.getUiAutomation().grantRuntimePermission(
                    instrumentation.getTargetContext().getPackageName(), Manifest.permission.ACCESS_LOCAL_NETWORK);
        }
        WeatherAlertApp app = (WeatherAlertApp) instrumentation.getTargetContext().getApplicationContext();
        originalContainer = app.getContainer();
        // http가 막힌 주소라 요청이 곧바로 실패한다. 켜져 있는 서버나 기기에 저장된 로그인에 영향을 주지 않는다.
        AppContainer container = new AppContainer("http://127.0.0.1/", new MemoryTokens(), new MemorySettings(),
                new NoPush(), new NoLocation());
        app.setContainer(container);
        session = container.session;
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
        ((WeatherAlertApp) instrumentation.getTargetContext().getApplicationContext())
                .setContainer(originalContainer);
    }

    @Test
    public void loginStateSwitchesScreens() {
        scenario = ActivityScenario.launch(MainActivity.class);
        assertLoginScreen();

        logIn();
        assertWeatherTab();

        session.logout();
        assertLoginScreen();
        onView(withId(R.id.notice)).check(matches(not(isDisplayed())));
    }

    @Test
    public void startsAtWeatherWhenAlreadyLoggedIn() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        assertWeatherTab();
    }

    @Test
    public void expiredSessionShowsNotice() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        SessionTestAccess.expire(session);

        assertLoginScreen();
        onView(withText(R.string.error_session_expired)).check(matches(isDisplayed()));
    }

    @Test
    public void selectedTabSurvivesRecreationAndBackReturnsToWeather() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.historyFragment)).perform(click());
        assertHistoryTab();

        scenario.recreate(); // 화면 회전과 같다
        assertHistoryTab();

        pressBack();
        assertWeatherTab();
    }

    @Test
    public void newLoginStartsAtWeatherNotAtPreviousTab() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.historyFragment)).perform(click());
        session.logout();
        assertLoginScreen();

        logIn();
        assertWeatherTab();
    }

    /** 앱이 뒤에 있는 동안 로그인이 풀리고 화면이 다시 만들어지는 경우. 저장된 화면 기록과 로그인 상태가 서로 다르다. */
    @Test
    public void recreationAfterLogoutInBackgroundShowsLogin() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.subscriptionsFragment)).perform(click());
        scenario.moveToState(Lifecycle.State.CREATED);
        session.logout();
        scenario.recreate();
        scenario.moveToState(Lifecycle.State.RESUMED);

        assertLoginScreen();
        logIn();
        assertWeatherTab();
    }

    @Test
    public void signupKeepsInputAfterRecreationAndShowsFieldErrors() {
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.goSignup)).perform(scrollTo(), click());
        onView(withId(R.id.email)).perform(typeText("abc"), closeSoftKeyboard());
        onView(withId(R.id.signup)).perform(scrollTo(), click());
        onView(withText(R.string.input_email_invalid)).check(matches(isDisplayed()));

        scenario.recreate();
        onView(withId(R.id.email)).check(matches(withText("abc")));
        onView(withText(R.string.input_email_invalid)).check(matches(isDisplayed()));

        pressBack();
        assertLoginScreen();
    }

    @Test
    public void subscriptionFormHidesBottomNavAndBackReturnsToList() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.subscriptionsFragment)).perform(click());
        onView(withId(R.id.add)).perform(click());
        onView(withText(R.string.title_subscription_new)).check(matches(isDisplayed()));
        onView(withId(R.id.bottomNav)).check(matches(not(isDisplayed())));

        scenario.recreate();
        onView(withText(R.string.title_subscription_new)).check(matches(isDisplayed()));

        pressBack();
        onView(withId(R.id.add)).check(matches(isDisplayed()));
        onView(withId(R.id.bottomNav)).check(matches(isDisplayed()));
    }

    @Test
    public void logoutMenuClearsTokens() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        openActionBarOverflowOrOptionsMenu(instrumentation.getTargetContext());
        onView(withText(R.string.action_logout)).perform(click());

        assertLoginScreen();
        assertNull(session.getTokens());
    }

    /** 알림을 누르면 날씨 탭으로 가고, 보던 화면은 그 탭에 그대로 남는다. */
    @Test
    public void notificationOpensWeatherAndKeepsPreviousTab() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.subscriptionsFragment)).perform(click());
        onView(withId(R.id.add)).perform(click());

        scenario.onActivity(activity -> instrumentation.callActivityOnNewIntent(activity, notificationIntent()));
        assertWeatherTab();

        onView(withId(R.id.subscriptionsFragment)).perform(click());
        onView(withText(R.string.title_subscription_new)).check(matches(isDisplayed()));

        pressBack();
        onView(withId(R.id.weatherFragment)).perform(click());
        assertWeatherTab();
    }

    @Test
    public void notificationWhileLoggedOutShowsLoginFirst() {
        scenario = ActivityScenario.launch(notificationIntent());
        assertLoginScreen();
        logIn();
        assertWeatherTab();
    }

    private Intent notificationIntent() {
        return new Intent(instrumentation.getTargetContext(), MainActivity.class)
                .putExtra("regionId", "1")
                .putExtra("forecastDate", "2026-12-15");
    }

    private void logIn() {
        session.login(new TokenPair("test-access", "test-refresh"));
    }

    private void assertLoginScreen() {
        instrumentation.waitForIdleSync();
        onView(withId(R.id.login)).check(matches(isDisplayed()));
        onView(withId(R.id.bottomNav)).check(matches(not(isDisplayed())));
    }

    /** 서버에 연결할 수 없으므로 날씨 탭에는 오류와 "다시 시도"가 보인다. */
    private void assertWeatherTab() {
        assertTab(R.string.error_network);
        onView(withId(R.id.region)).check(matches(isDisplayed()));
    }

    /** 서버에 연결할 수 없으므로 이력 탭에도 같은 오류가 보인다. 어느 탭인지는 하단 탭의 선택으로 확인한다. */
    private void assertHistoryTab() {
        assertTab(R.string.error_network);
        onView(withId(R.id.historyFragment)).check(matches(isSelected()));
    }

    private void assertTab(int message) {
        waitUntilDisplayed(message);
        onView(withId(R.id.bottomNav)).check(matches(isDisplayed()));
        onView(withId(R.id.login)).check(doesNotExist());
    }

    /** 알림을 누르면 화면을 다시 불러온다. 그동안은 문구가 숨겨져 있으므로 잠깐 기다린다. */
    private void waitUntilDisplayed(int message) {
        long deadline = SystemClock.uptimeMillis() + 5_000;
        while (true) {
            instrumentation.waitForIdleSync();
            try {
                onView(withText(message)).check(matches(isDisplayed()));
                return;
            } catch (NoMatchingViewException | AssertionError e) {
                if (SystemClock.uptimeMillis() > deadline) {
                    throw e;
                }
                SystemClock.sleep(100);
            }
        }
    }

    private static final class MemoryTokens implements TokenStorage {

        private volatile TokenPair saved;

        @Override
        public TokenPair load() {
            return saved;
        }

        @Override
        public void save(@NonNull TokenPair tokens) {
            saved = tokens;
        }

        @Override
        public void clear() {
            saved = null;
        }
    }

    private static final class MemorySettings implements SettingsStorage {

        private Long regionId;

        @Override
        public Long getRegionId() {
            return regionId;
        }

        @Override
        public void setRegionId(long regionId) {
            this.regionId = regionId;
        }

        @Override
        public String getInstallationId() {
            return null;
        }

        @Override
        public void setInstallationId(String installationId) {
        }
    }

    /** 기기의 실제 위치에 따라 결과가 달라지지 않게 한다. */
    private static final class NoLocation implements LocationSource {

        @Override
        public boolean isAllowed() {
            return false;
        }

        @Override
        public boolean isTurnedOn() {
            return false;
        }

        @Override
        public void find(@NonNull Duration timeout, @NonNull Callback callback) {
            callback.onFound(null);
        }
    }

    /** 테스트가 실제 FCM 등록을 바꾸지 않게 한다. */
    private static final class NoPush implements PushRegistration {

        @Override
        public void register() {
        }

        @Override
        public void unregister() {
        }
    }
}
