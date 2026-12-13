package io.github.laeva95.weatheralert.ui.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;

import io.github.laeva95.weatheralert.FakeWeatherApi;
import io.github.laeva95.weatheralert.MemorySettingsStorage;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.GsonFactory;
import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.data.repository.ApiExecutor;
import io.github.laeva95.weatheralert.data.repository.WeatherRepository;

import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** 날씨 화면의 상태 변화를 화면 없이 확인한다. */
public class WeatherViewModelTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 13);
    private static final LocalDate TOMORROW = TODAY.plusDays(1);
    private static final RegionResponse JONGNO = new RegionResponse(1, "서울특별시 종로구");
    private static final RegionResponse BUSAN = new RegionResponse(3, "부산광역시 중구");

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    private final FakeWeatherApi api = new FakeWeatherApi();
    private final MemorySettingsStorage settings = new MemorySettingsStorage();
    private final MovableClock clock = new MovableClock(Instant.parse("2026-12-13T06:00:00Z")); // 서울 15시

    @Test
    public void 처음에는_첫_지역의_첫_날짜를_보여_준다() {
        WeatherViewModel viewModel = loaded(TODAY, TOMORROW);

        assertSame(JONGNO, viewModel.getSelectedRegion().getValue());
        assertEquals(TODAY, viewModel.getSelectedDate().getValue());
        assertEquals(1, api.dateCalls.get(0).id);
    }

    @Test
    public void 마지막에_고른_지역으로_시작한다() {
        settings.regionId = BUSAN.id;
        assertSame(BUSAN, loaded(TODAY).getSelectedRegion().getValue());
    }

    @Test
    public void 기억한_지역이_목록에_없으면_첫_지역을_쓴다() {
        settings.regionId = 999L;
        assertSame(JONGNO, loaded(TODAY).getSelectedRegion().getValue());
    }

    @Test
    public void 예보는_날짜마다_한_번만_불러온다() {
        WeatherViewModel viewModel = loaded(TODAY, TOMORROW);

        viewModel.getForecast(TODAY);
        viewModel.getForecast(TODAY);
        viewModel.getForecast(TOMORROW);

        assertEquals(2, api.forecastCalls.size());
    }

    @Test
    public void 날짜_이동은_양_끝에서_멈춘다() {
        WeatherViewModel viewModel = loaded(TODAY, TOMORROW);

        viewModel.moveDate(-1);
        assertEquals(TODAY, viewModel.getSelectedDate().getValue());
        viewModel.moveDate(1);
        viewModel.moveDate(1);
        assertEquals(TOMORROW, viewModel.getSelectedDate().getValue());
    }

    @Test
    public void 지역을_바꾸면_보던_날짜를_유지하고_예보를_다시_불러온다() {
        WeatherViewModel viewModel = loaded(TODAY, TOMORROW);
        viewModel.selectDate(TOMORROW);
        LiveData<Resource<ForecastResponse>> tomorrow = viewModel.getForecast(TOMORROW);
        last(api.forecastCalls).succeed(forecast(TOMORROW));

        viewModel.selectRegion(BUSAN);
        assertEquals(Resource.Status.LOADING, tomorrow.getValue().status);
        last(api.dateCalls).succeed(List.of(TODAY, TOMORROW));

        assertEquals(TOMORROW, viewModel.getSelectedDate().getValue());
        assertEquals(2, api.forecastCalls.size());
        assertEquals(BUSAN.id, last(api.forecastCalls).id);
        assertEquals(Long.valueOf(BUSAN.id), settings.regionId);
    }

    @Test
    public void 같은_지역을_다시_고르면_아무것도_하지_않는다() {
        WeatherViewModel viewModel = loaded(TODAY);
        viewModel.selectRegion(new RegionResponse(JONGNO.id, JONGNO.fullName));
        assertEquals(1, api.dateCalls.size());
    }

    @Test
    public void 늦게_도착한_이전_지역의_응답은_버린다() {
        WeatherViewModel viewModel = loaded(TODAY);
        LiveData<Resource<ForecastResponse>> today = viewModel.getForecast(TODAY);
        viewModel.selectRegion(BUSAN);
        viewModel.selectRegion(JONGNO);

        api.forecastCalls.get(0).succeed(forecast(TODAY)); // 처음 종로구의 예보
        api.dateCalls.get(1).succeed(List.of(TOMORROW)); // 부산의 날짜

        assertEquals(Resource.Status.LOADING, today.getValue().status);
        assertEquals(Resource.Status.LOADING, viewModel.getDates().getValue().status);
        assertEquals(TODAY, viewModel.getSelectedDate().getValue());
    }

    @Test
    public void 지역_목록부터_실패하면_다시_시도할_때_지역부터_불러온다() {
        WeatherViewModel viewModel = create();
        api.regionCalls.get(0).failToConnect();
        assertEquals(ErrorCode.NETWORK, viewModel.getDates().getValue().error.code);

        viewModel.retry();
        assertEquals(2, api.regionCalls.size());
    }

    @Test
    public void 날짜만_실패하면_지역은_그대로_두고_날짜만_다시_불러온다() {
        WeatherViewModel viewModel = create();
        api.regionCalls.get(0).succeed(List.of(JONGNO, BUSAN));
        api.dateCalls.get(0).failToConnect();

        viewModel.retry();

        assertEquals(1, api.regionCalls.size());
        assertEquals(2, api.dateCalls.size());
    }

    @Test
    public void 하루_예보만_실패하면_그_날짜만_다시_시도한다() {
        WeatherViewModel viewModel = loaded(TODAY, TOMORROW);
        LiveData<Resource<ForecastResponse>> today = viewModel.getForecast(TODAY);
        api.forecastCalls.get(0).failToConnect();
        assertEquals(Resource.Status.ERROR, today.getValue().status);

        viewModel.retryForecast(TODAY);
        last(api.forecastCalls).succeed(forecast(TODAY));

        assertEquals(Resource.Status.SUCCESS, today.getValue().status);
        assertEquals(1, api.dateCalls.size());
    }

    @Test
    public void 화면이_먼저_복원되면_날짜가_온_뒤에_예보를_불러온다() {
        WeatherViewModel viewModel = create();
        viewModel.getForecast(TODAY);
        assertEquals(0, api.forecastCalls.size());

        api.regionCalls.get(0).succeed(List.of(JONGNO));
        api.dateCalls.get(0).succeed(List.of(TODAY));
        assertEquals(1, api.forecastCalls.size());
    }

    @Test
    public void 날짜를_알린_순간_새로_열린_화면도_한_번만_불러온다() {
        WeatherViewModel viewModel = create();
        viewModel.getDates().observeForever(result -> {
            if (result.status == Resource.Status.SUCCESS) {
                viewModel.getForecast(TODAY);
            }
        });
        api.regionCalls.get(0).succeed(List.of(JONGNO));
        api.dateCalls.get(0).succeed(List.of(TODAY));

        assertEquals(1, api.forecastCalls.size());
    }

    @Test
    public void 오래된_예보만_다시_불러온다() {
        WeatherViewModel viewModel = loaded(TODAY);
        clock.move(WeatherViewModel.STALE_AFTER);
        viewModel.refreshIfStale();
        assertEquals(1, api.dateCalls.size());

        clock.move(Duration.ofMinutes(1));
        viewModel.refreshIfStale();
        assertEquals(2, api.dateCalls.size());
    }

    @Test
    public void 자정이_지나면_사라진_날짜_대신_새_첫_날짜를_보여_준다() {
        clock.now = Instant.parse("2026-12-13T14:55:00Z"); // 서울 23시 55분
        WeatherViewModel viewModel = loaded(TODAY, TOMORROW);

        clock.move(Duration.ofMinutes(10));
        viewModel.refreshIfStale();
        last(api.dateCalls).succeed(List.of(TOMORROW));

        assertEquals(TOMORROW, viewModel.getSelectedDate().getValue());
    }

    @Test
    public void 지역_목록이_비어_있어도_멈추지_않는다() {
        WeatherViewModel viewModel = create();
        api.regionCalls.get(0).succeed(List.of());
        viewModel.moveDate(1);

        assertEquals(List.of(), viewModel.getDates().getValue().data);
        assertEquals(0, api.dateCalls.size());
    }

    private WeatherViewModel create() {
        return new WeatherViewModel(new WeatherRepository(api,
                new ApiExecutor(new ApiErrorParser(GsonFactory.create())), settings), clock);
    }

    private WeatherViewModel loaded(LocalDate... dates) {
        WeatherViewModel viewModel = create();
        api.regionCalls.get(0).succeed(List.of(JONGNO, BUSAN));
        api.dateCalls.get(0).succeed(List.of(dates));
        return viewModel;
    }

    private static ForecastResponse forecast(LocalDate date) {
        ForecastResponse forecast = new ForecastResponse();
        forecast.date = date;
        return forecast;
    }

    private static <T> T last(List<T> list) {
        return list.get(list.size() - 1);
    }

    /** 시간을 마음대로 옮길 수 있는 서울 시계 */
    private static final class MovableClock extends Clock {

        Instant now;

        MovableClock(Instant now) {
            this.now = now;
        }

        void move(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("Asia/Seoul");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }
}
