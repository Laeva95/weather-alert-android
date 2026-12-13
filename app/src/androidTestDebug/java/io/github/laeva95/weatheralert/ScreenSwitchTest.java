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
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertNull;

import android.Manifest;
import android.app.Instrumentation;
import android.os.Build;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import io.github.laeva95.weatheralert.data.auth.SessionManager;
import io.github.laeva95.weatheralert.data.auth.SessionTestAccess;
import io.github.laeva95.weatheralert.data.auth.TokenPair;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** 로그인 상태에 따라 화면이 바뀌고, 화면이 다시 만들어져도 유지되는지 확인한다. 서버는 필요 없다. */
@RunWith(AndroidJUnit4.class)
public class ScreenSwitchTest {

    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private SessionManager session;
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            // 권한 창이 화면을 가리지 않게 미리 허용한다.
            instrumentation.getUiAutomation().grantRuntimePermission(
                    instrumentation.getTargetContext().getPackageName(), Manifest.permission.ACCESS_LOCAL_NETWORK);
        }
        session = ((WeatherAlertApp) instrumentation.getTargetContext().getApplicationContext())
                .getContainer().session;
        session.logout();
    }

    @After
    public void tearDown() {
        if (scenario != null) {
            scenario.close();
        }
        session.logout();
    }

    @Test
    public void loginStateSwitchesScreens() {
        scenario = ActivityScenario.launch(MainActivity.class);
        assertLoginScreen();

        logIn();
        assertTab(R.string.placeholder_weather);

        session.logout();
        assertLoginScreen();
        onView(withId(R.id.notice)).check(matches(not(isDisplayed())));
    }

    @Test
    public void startsAtWeatherWhenAlreadyLoggedIn() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        assertTab(R.string.placeholder_weather);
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
        assertTab(R.string.placeholder_history);

        scenario.recreate(); // 화면 회전과 같다
        assertTab(R.string.placeholder_history);

        pressBack();
        assertTab(R.string.placeholder_weather);
    }

    @Test
    public void newLoginStartsAtWeatherNotAtPreviousTab() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.historyFragment)).perform(click());
        session.logout();
        assertLoginScreen();

        logIn();
        assertTab(R.string.placeholder_weather);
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
        assertTab(R.string.placeholder_weather);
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
    public void logoutMenuClearsTokens() {
        logIn();
        scenario = ActivityScenario.launch(MainActivity.class);
        openActionBarOverflowOrOptionsMenu(instrumentation.getTargetContext());
        onView(withText(R.string.action_logout)).perform(click());

        assertLoginScreen();
        assertNull(session.getTokens());
    }

    private void logIn() {
        session.login(new TokenPair("test-access", "test-refresh"));
    }

    private void assertLoginScreen() {
        instrumentation.waitForIdleSync();
        onView(withId(R.id.login)).check(matches(isDisplayed()));
        onView(withId(R.id.bottomNav)).check(matches(not(isDisplayed())));
    }

    private void assertTab(int message) {
        instrumentation.waitForIdleSync();
        onView(withText(message)).check(matches(isDisplayed()));
        onView(withId(R.id.bottomNav)).check(matches(isDisplayed()));
        onView(withId(R.id.login)).check(doesNotExist());
    }
}
