package io.github.laeva95.weatheralert.ui.subscription;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import io.github.laeva95.weatheralert.FakeCall;
import io.github.laeva95.weatheralert.FakeWeatherApi;
import io.github.laeva95.weatheralert.MemorySettingsStorage;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.GsonFactory;
import io.github.laeva95.weatheralert.data.remote.MemberApi;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.data.repository.ApiExecutor;
import io.github.laeva95.weatheralert.data.repository.MemberRepository;
import io.github.laeva95.weatheralert.data.repository.SubscriptionRepository;
import io.github.laeva95.weatheralert.data.repository.WeatherRepository;

import org.junit.Rule;
import org.junit.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import retrofit2.Call;

/** 알림 등록/수정 화면의 상태 변화를 화면 없이 확인한다. */
public class SubscriptionFormViewModelTest {

    private static final MemberResponse VERIFIED = new MemberResponse(1, "me@example.com", "나", true);
    private static final MemberResponse NOT_VERIFIED = new MemberResponse(1, "me@example.com", "나", false);
    private static final SubscriptionResponse SAVED = new SubscriptionResponse(5, 3, "부산광역시 중구",
            LocalTime.of(21, 30), null, -5, null, NotificationChannel.LOG, true);

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    private final FakeWeatherApi weatherApi = new FakeWeatherApi();
    private final FakeSubscriptionApi api = new FakeSubscriptionApi();
    private final FakeMemberApi memberApi = new FakeMemberApi();
    private final MemorySettingsStorage settings = new MemorySettingsStorage();

    @Test
    public void 새_알림은_날씨에서_고른_지역과_앱_푸시를_미리_고른다() {
        settings.regionId = 3L;
        SubscriptionInput input = input(opened(SubscriptionFormViewModel.NEW, VERIFIED));

        assertEquals(Long.valueOf(3), input.regionId);
        assertEquals(LocalTime.of(7, 0), input.notifyTime);
        assertEquals(NotificationChannel.PUSH, input.channel);
    }

    @Test
    public void 이메일을_인증하지_않아도_앱_푸시를_고를_수_있다() {
        SubscriptionInput input = input(opened(SubscriptionFormViewModel.NEW, NOT_VERIFIED));

        assertEquals(NotificationChannel.PUSH, input.channel);
        assertNull(input.regionId);
    }

    @Test
    public void 수정은_기존_값을_채우고_비운_조건은_null로_보낸다() {
        SubscriptionFormViewModel viewModel = opened(5, VERIFIED);
        api.getCalls.get(0).succeed(SAVED);
        SubscriptionInput input = input(viewModel);
        assertEquals("-5", input.minTemp);
        assertEquals("", input.rainProbability);

        input.minTemp = "";
        input.rainProbability = "60";
        viewModel.save();

        assertEquals(0, api.createCalls.size());
        assertEquals(5, api.updateCalls.get(0).id);
        SubscriptionRequest request = (SubscriptionRequest) api.updateCalls.get(0).argument;
        assertEquals(Integer.valueOf(60), request.rainProbabilityThreshold);
        assertNull(request.minTempBelow);
        assertEquals(LocalTime.of(21, 30), request.notifyTime);
    }

    @Test
    public void 불러오지_못하면_오류를_보여_주고_다시_시도한다() {
        SubscriptionFormViewModel viewModel = create(5);
        weatherApi.regionCalls.get(0).failToConnect();
        assertEquals(ErrorCode.NETWORK, viewModel.getInput().getValue().error.code);
        viewModel.save(); // 입력칸이 없을 때는 아무 일도 없다

        viewModel.load();
        open(1, VERIFIED);
        api.getCalls.get(0).fail(404, "SUBSCRIPTION_NOT_FOUND");
        assertEquals(ErrorCode.SUBSCRIPTION_NOT_FOUND, viewModel.getInput().getValue().error.code);
    }

    @Test
    public void 잘못된_입력은_보내지_않고_칸별로_알린다() {
        SubscriptionFormViewModel viewModel = opened(SubscriptionFormViewModel.NEW, VERIFIED);
        viewModel.save();
        assertEquals(Set.of("regionId", "anyConditionPresent"), viewModel.getInputErrors().getValue().keySet());

        SubscriptionInput input = input(viewModel);
        input.regionId = 1L;
        input.rainProbability = "101";
        input.minTemp = "-";
        input.maxTemp = "-51";
        viewModel.save();
        assertEquals(Set.of("rainProbabilityThreshold", "minTempBelow", "maxTempAbove"),
                viewModel.getInputErrors().getValue().keySet());
        assertEquals(0, api.createCalls.size());

        input.rainProbability = "0";
        input.minTemp = "-50";
        input.maxTemp = "50";
        viewModel.save();
        assertTrue(viewModel.getInputErrors().getValue().isEmpty());
        assertEquals(1, api.createCalls.size());
    }

    @Test
    public void 저장을_연달아_눌러도_한_번만_보내고_실패하면_다시_누를_수_있다() {
        SubscriptionFormViewModel viewModel = opened(SubscriptionFormViewModel.NEW, VERIFIED);
        SubscriptionInput input = input(viewModel);
        input.regionId = 1L;
        input.rainProbability = "60";
        viewModel.save();
        viewModel.save();
        assertEquals(1, api.createCalls.size());

        api.createCalls.get(0).fail(409, "DUPLICATE_SUBSCRIPTION");
        assertEquals(ErrorCode.DUPLICATE_SUBSCRIPTION, viewModel.getResult().getValue().error.code);

        viewModel.save();
        api.createCalls.get(1).succeed(SAVED);
        assertEquals(Resource.Status.SUCCESS, viewModel.getResult().getValue().status);
    }

    @Test
    public void 메일로_인증하고_돌아오면_인증_상태만_바뀌고_입력은_그대로다() {
        SubscriptionFormViewModel viewModel = opened(SubscriptionFormViewModel.NEW, NOT_VERIFIED);
        SubscriptionInput input = input(viewModel);
        input.rainProbability = "60";

        viewModel.refreshVerification();
        memberApi.meCalls.get(1).failToConnect();
        assertEquals(NOT_VERIFIED, viewModel.getMember().getValue());

        viewModel.refreshVerification();
        memberApi.meCalls.get(2).succeed(VERIFIED);
        assertEquals(VERIFIED, viewModel.getMember().getValue());
        assertEquals("60", input(viewModel).rainProbability);

        viewModel.refreshVerification(); // 이미 인증했으면 더 묻지 않는다
        assertEquals(3, memberApi.meCalls.size());
    }

    @Test
    public void 인증_메일을_보냈는데_이미_인증된_상태면_내_정보를_새로_고친다() {
        SubscriptionFormViewModel viewModel = opened(SubscriptionFormViewModel.NEW, NOT_VERIFIED);
        viewModel.sendVerificationEmail();
        viewModel.sendVerificationEmail();
        assertEquals(1, memberApi.resendCalls.size());

        memberApi.resendCalls.get(0).fail(409, "EMAIL_ALREADY_VERIFIED");
        memberApi.meCalls.get(1).succeed(VERIFIED);
        assertTrue(viewModel.getMember().getValue().emailVerified);
    }

    private SubscriptionFormViewModel create(long id) {
        ApiExecutor executor = new ApiExecutor(new ApiErrorParser(GsonFactory.create()));
        return new SubscriptionFormViewModel(id, new SubscriptionRepository(api, executor),
                new WeatherRepository(weatherApi, executor, settings), new MemberRepository(memberApi, executor));
    }

    private SubscriptionFormViewModel opened(long id, MemberResponse member) {
        SubscriptionFormViewModel viewModel = create(id);
        open(0, member);
        return viewModel;
    }

    private void open(int attempt, MemberResponse member) {
        weatherApi.regionCalls.get(attempt).succeed(List.of(
                new RegionResponse(1, "서울특별시", "종로구", "서울특별시 종로구", 37.5735, 126.9790),
                new RegionResponse(3, "부산광역시", "중구", "부산광역시 중구", 35.1063, 129.0323)));
        memberApi.meCalls.get(0).succeed(member);
    }

    private static SubscriptionInput input(SubscriptionFormViewModel viewModel) {
        return viewModel.getInput().getValue().data;
    }

    private static final class FakeMemberApi implements MemberApi {

        final List<FakeCall<MemberResponse>> meCalls = new ArrayList<>();
        final List<FakeCall<Void>> resendCalls = new ArrayList<>();

        @Override
        public Call<MemberResponse> me() {
            return FakeCall.addTo(meCalls, 0, null);
        }

        @Override
        public Call<Void> resendVerificationEmail() {
            return FakeCall.addTo(resendCalls, 0, null);
        }
    }
}
