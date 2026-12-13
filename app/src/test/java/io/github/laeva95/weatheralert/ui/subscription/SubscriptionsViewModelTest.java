package io.github.laeva95.weatheralert.ui.subscription;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.GsonFactory;
import io.github.laeva95.weatheralert.data.remote.dto.EnabledRequest;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.data.repository.ApiExecutor;
import io.github.laeva95.weatheralert.data.repository.SubscriptionRepository;

import org.junit.Rule;
import org.junit.Test;

import java.time.LocalTime;
import java.util.List;

/** 내 알림 목록의 상태 변화를 화면 없이 확인한다. */
public class SubscriptionsViewModelTest {

    private static final SubscriptionResponse MORNING = subscription(1);
    private static final SubscriptionResponse EVENING = subscription(2);

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    private final FakeSubscriptionApi api = new FakeSubscriptionApi();
    private final SubscriptionsViewModel viewModel = new SubscriptionsViewModel(
            new SubscriptionRepository(api, new ApiExecutor(new ApiErrorParser(GsonFactory.create()))));

    @Test
    public void 처음에_실패하면_화면_전체에_오류를_보여_주고_다시_시도할_수_있다() {
        viewModel.load();
        api.listCalls.get(0).failToConnect();
        assertEquals(ErrorCode.NETWORK, viewModel.getItems().getValue().error.code);

        viewModel.load();
        api.listCalls.get(1).succeed(List.of(MORNING));
        assertEquals(1, items().size());
    }

    @Test
    public void 이미_목록이_있으면_새로_고치기에_실패해도_목록을_유지한다() {
        loaded();
        viewModel.load();
        assertEquals(2, items().size());

        api.listCalls.get(1).failToConnect();
        assertEquals(2, items().size());
        assertEquals(ErrorCode.NETWORK, viewModel.getActionError().getValue().code);

        viewModel.actionErrorShown();
        assertNull(viewModel.getActionError().getValue());
    }

    @Test
    public void 끄면_응답_전에_화면부터_바뀌고_그동안_다시_누를_수_없다() {
        loaded();
        viewModel.changeEnabled(1, false);
        viewModel.changeEnabled(1, true);
        viewModel.delete(1);

        assertFalse(items().get(0).subscription.enabled);
        assertTrue(items().get(0).busy);
        assertFalse(items().get(1).busy);
        assertEquals(1, api.enabledCalls.size());
        assertFalse(((EnabledRequest) api.enabledCalls.get(0).argument).enabled);
        assertEquals(0, api.deleteCalls.size());

        api.enabledCalls.get(0).succeed(MORNING.withEnabled(false));
        assertFalse(items().get(0).subscription.enabled);
        assertFalse(items().get(0).busy);
    }

    @Test
    public void 끄기에_실패하면_켜진_상태로_되돌린다() {
        loaded();
        viewModel.changeEnabled(1, false);
        api.enabledCalls.get(0).failToConnect();

        assertTrue(items().get(0).subscription.enabled);
        assertFalse(items().get(0).busy);
        assertEquals(ErrorCode.NETWORK, viewModel.getActionError().getValue().code);
    }

    @Test
    public void 끄기_전에_출발한_목록_응답이_늦게_와도_되돌아가지_않는다() {
        loaded();
        viewModel.load();
        viewModel.changeEnabled(1, false);
        api.enabledCalls.get(0).succeed(MORNING.withEnabled(false));

        api.listCalls.get(1).succeed(List.of(MORNING, EVENING));

        assertFalse(items().get(0).subscription.enabled);
    }

    @Test
    public void 삭제_중에_불러온_목록이_늦게_와도_삭제한_알림이_다시_나타나지_않는다() {
        loaded();
        viewModel.delete(1);
        viewModel.load();
        api.deleteCalls.get(0).succeed(null);
        api.listCalls.get(1).succeed(List.of(MORNING, EVENING));

        assertEquals(1, items().size());
        assertEquals(2, items().get(0).subscription.id);
    }

    @Test
    public void 삭제는_성공한_뒤에_목록에서_빠진다() {
        loaded();
        viewModel.delete(1);
        assertEquals(2, items().size());
        assertTrue(items().get(0).busy);

        api.deleteCalls.get(0).failToConnect();
        assertEquals(2, items().size());
        assertFalse(items().get(0).busy);

        viewModel.delete(1);
        api.deleteCalls.get(1).succeed(null);
        assertEquals(1, items().size());
    }

    @Test
    public void 이미_지워진_알림을_삭제하면_오류_없이_목록에서_뺀다() {
        loaded();
        viewModel.delete(1);
        api.deleteCalls.get(0).fail(404, "SUBSCRIPTION_NOT_FOUND");

        assertEquals(1, items().size());
        assertNull(viewModel.getActionError().getValue());
    }

    @Test
    public void 이미_지워진_알림을_끄면_알려_주고_목록에서_뺀다() {
        loaded();
        viewModel.changeEnabled(1, false);
        api.enabledCalls.get(0).fail(404, "SUBSCRIPTION_NOT_FOUND");

        assertEquals(1, items().size());
        assertEquals(ErrorCode.SUBSCRIPTION_NOT_FOUND, viewModel.getActionError().getValue().code);
    }

    private void loaded() {
        viewModel.load();
        assertEquals(Resource.Status.LOADING, viewModel.getItems().getValue().status);
        api.listCalls.get(0).succeed(List.of(MORNING, EVENING));
    }

    private List<SubscriptionItem> items() {
        return viewModel.getItems().getValue().data;
    }

    private static SubscriptionResponse subscription(long id) {
        return new SubscriptionResponse(id, 1, "서울특별시 종로구", LocalTime.of(7, 0), 60, null, null,
                NotificationChannel.LOG, true);
    }
}
