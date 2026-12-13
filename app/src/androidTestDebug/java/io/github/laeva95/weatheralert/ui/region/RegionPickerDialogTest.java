package io.github.laeva95.weatheralert.ui.region;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.MainActivity;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** 시/도 → 시/군/구 선택 창. 서버도 로그인도 필요 없다. */
@RunWith(AndroidJUnit4.class)
public class RegionPickerDialogTest {

    private static final String SEOUL = "서울특별시";
    private static final String GYEONGGI = "경기도";
    private static final String SEJONG = "세종특별자치시";

    private static Long selected;
    private static RegionResponse picked;

    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        selected = 9L;
        picked = null;
        scenario = ActivityScenario.launch(MainActivity.class);
        scenario.onActivity(activity -> {
            TestHost host = new TestHost();
            activity.getSupportFragmentManager().beginTransaction().add(host, "host").commitNow();
            RegionPickerDialog.open(host);
            RegionPickerDialog.open(host); // 두 번 눌러도 창은 하나
        });
    }

    @After
    public void tearDown() {
        scenario.close();
    }

    @Test
    public void picksSidoThenSigungu() {
        inDialog(R.string.title_pick_sido);
        onView(withText(GYEONGGI)).inRoot(isDialog()).check(matches(isChecked()));
        tapItem(SEOUL);
        onView(withText("강남구")).inRoot(isDialog()).check(matches(not(isChecked())));
        tapItem("강남구");

        assertEquals(2, picked.id);
        onView(withText(SEOUL)).check(doesNotExist());
    }

    @Test
    public void backReturnsToSidoThenCloses() {
        tapItem(GYEONGGI);
        onView(withText("수원시 팔달구")).inRoot(isDialog()).check(matches(isChecked()));

        scenario.recreate(); // 화면 회전과 같다. 시/군/구 단계가 유지된다
        onView(withText("수원시 팔달구")).inRoot(isDialog()).check(matches(isChecked()));

        pressBack();
        inDialog(R.string.title_pick_sido);
        tapItem(GYEONGGI);
        onView(withText(R.string.action_back)).inRoot(isDialog()).perform(click());
        inDialog(R.string.title_pick_sido);

        pressBack();
        onView(withText(R.string.title_pick_sido)).check(doesNotExist());
        assertNull(picked);
    }

    @Test
    public void sidoWithOneRegionIsPickedAtOnceEvenAfterRecreation() {
        scenario.recreate();
        tapItem(SEJONG);

        assertEquals(50, picked.id);
        onView(withText(SEJONG)).check(doesNotExist());
    }

    private static void inDialog(int title) {
        onView(withText(title)).inRoot(isDialog()).check(matches(isDisplayed()));
    }

    private static void tapItem(String name) {
        onData(is(name)).inRoot(isDialog()).perform(click());
    }

    /** 창을 여는 화면 대신 쓴다. */
    public static final class TestHost extends Fragment implements RegionPickerDialog.Host {

        @NonNull
        @Override
        public LiveData<List<RegionResponse>> getRegions() {
            return new MutableLiveData<>(List.of(
                    new RegionResponse(2, SEOUL, "강남구", "서울특별시 강남구", 0, 0),
                    new RegionResponse(1, SEOUL, "종로구", "서울특별시 종로구", 0, 0),
                    new RegionResponse(8, GYEONGGI, "수원시 장안구", "경기도 수원시 장안구", 0, 0),
                    new RegionResponse(9, GYEONGGI, "수원시 팔달구", "경기도 수원시 팔달구", 0, 0),
                    new RegionResponse(50, SEJONG, SEJONG, SEJONG, 0, 0)));
        }

        @Nullable
        @Override
        public Long getSelectedRegionId() {
            return selected;
        }

        @Override
        public void onRegionPicked(@NonNull RegionResponse region) {
            picked = region;
        }
    }
}
