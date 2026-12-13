package io.github.laeva95.weatheralert.ui.history;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import io.github.laeva95.weatheralert.FakeCall;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.GsonFactory;
import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;
import io.github.laeva95.weatheralert.data.remote.dto.PageResponse;
import io.github.laeva95.weatheralert.data.repository.ApiExecutor;
import io.github.laeva95.weatheralert.data.repository.HistoryRepository;

import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

/** 이어 붙이기와 새로 고침을 화면 없이 확인한다. id가 클수록 최신이다. */
public class HistoryViewModelTest {

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    /** FakeCall의 id에는 요청한 페이지 번호가 들어 있다. */
    private final List<FakeCall<PageResponse<HistoryResponse>>> calls = new ArrayList<>();
    private final HistoryViewModel viewModel = new HistoryViewModel(new HistoryRepository(
            (page, size) -> FakeCall.addTo(calls, page, size),
            new ApiExecutor(new ApiErrorParser(GsonFactory.create()))));

    @Test
    public void 처음에_실패하면_화면_전체에_오류를_보여_주고_다시_시도할_수_있다() {
        viewModel.refresh();
        assertEquals(Resource.Status.LOADING, viewModel.getList().getValue().status);
        calls.get(0).failToConnect();
        assertEquals(ErrorCode.NETWORK, viewModel.getList().getValue().error.code);
        assertNull(viewModel.getRefreshError().getValue());

        viewModel.refresh();
        calls.get(1).succeed(page(3, 1, false));
        assertIds(3, 1);
    }

    @Test
    public void 끝에_가까워지면_다음_페이지를_한_번만_불러와_이어_붙인다() {
        loaded(100, 81, true);
        viewModel.loadMore();
        viewModel.loadMore();
        assertEquals(2, calls.size());
        assertEquals(1, calls.get(1).id);
        assertTrue(list().loadingMore);

        calls.get(1).succeed(page(80, 61, true));
        assertIds(100, 61);
        assertFalse(list().loadingMore);

        viewModel.loadMore();
        assertEquals(2, calls.get(2).id);
        calls.get(2).succeed(page(60, 55, false));
        assertIds(100, 55);

        viewModel.loadMore();
        assertEquals("마지막 페이지 뒤에는 요청하지 않는다", 3, calls.size());
    }

    @Test
    public void 다음_페이지에_실패하면_목록은_두고_다시_시도를_기다린다() {
        loaded(100, 81, true);
        viewModel.loadMore();
        calls.get(1).failToConnect();
        assertIds(100, 81);
        assertEquals(ErrorCode.NETWORK, list().moreError.code);

        viewModel.loadMore();
        assertEquals("스크롤만으로 계속 요청하지 않는다", 2, calls.size());

        viewModel.retryMore();
        assertNull(list().moreError);
        calls.get(2).succeed(page(80, 61, false));
        assertIds(100, 61);
    }

    @Test
    public void 보는_동안_새_이력이_생겨_페이지가_밀려도_겹치지_않는다() {
        loaded(100, 81, true);
        viewModel.loadMore();
        // 이력 3건이 새로 생겨 다음 페이지가 83부터 시작한다
        calls.get(1).succeed(page(83, 64, true));
        assertIds(100, 64);

        // 37건을 불러왔으므로 다음도 1페이지. 지금까지 불러온 개수로 정해서 빠지는 이력이 없다
        viewModel.loadMore();
        assertEquals(1, calls.get(2).id);
        calls.get(2).succeed(page(83, 64, true));
        assertEquals("모두 이미 본 이력이면 처음부터 다시 불러온다", 0, calls.get(3).id);
        calls.get(3).succeed(page(103, 84, true));
        assertIds(103, 64);

        viewModel.loadMore();
        assertEquals(2, calls.get(4).id);
        calls.get(4).succeed(page(63, 44, true));
        assertIds(103, 44);
    }

    @Test
    public void 새로_고치면_새_이력만_앞에_붙고_더_불러온_것은_남는다() {
        loaded(100, 81, true);
        viewModel.loadMore();
        calls.get(1).succeed(page(80, 61, true));

        viewModel.refresh();
        assertTrue(viewModel.getRefreshing().getValue());
        assertIds(100, 61);
        calls.get(2).succeed(page(102, 83, true));
        assertFalse(viewModel.getRefreshing().getValue());
        assertIds(102, 61);
    }

    @Test
    public void 새_이력이_한_페이지를_넘으면_사이가_비지_않게_처음부터_보여_준다() {
        loaded(100, 81, true);
        viewModel.refresh();
        calls.get(1).succeed(page(130, 111, true));
        assertIds(130, 111);

        viewModel.loadMore();
        assertEquals(1, calls.get(2).id);
    }

    @Test
    public void 새로_고치기에_실패하면_목록은_두고_알리기만_한다() {
        loaded(100, 81, true);
        viewModel.refresh();
        calls.get(1).failToConnect();
        assertIds(100, 81);
        assertFalse(viewModel.getRefreshing().getValue());
        assertEquals(ErrorCode.NETWORK, viewModel.getRefreshError().getValue().code);

        viewModel.refreshErrorShown();
        assertNull(viewModel.getRefreshError().getValue());
    }

    @Test
    public void 새로_고친_뒤에_늦게_온_다음_페이지는_버린다() {
        loaded(100, 81, true);
        viewModel.loadMore();
        viewModel.refresh();
        viewModel.loadMore();
        assertEquals("새로 고치는 동안에는 다음 페이지를 요청하지 않는다", 3, calls.size());

        calls.get(2).succeed(page(130, 111, true));
        calls.get(1).succeed(page(80, 61, true));
        assertIds(130, 111);
        assertFalse(list().loadingMore);
    }

    private void loaded(long from, long to, boolean hasNext) {
        viewModel.refresh();
        calls.get(0).succeed(page(from, to, hasNext));
    }

    private HistoryList list() {
        return viewModel.getList().getValue().data;
    }

    /** from부터 to까지 1씩 줄어드는 id가 빠짐도 겹침도 없이 있는지 */
    private void assertIds(long from, long to) {
        assertEquals(ids(from, to), list().items.stream().map(item -> item.id).collect(Collectors.toList()));
    }

    private static PageResponse<HistoryResponse> page(long from, long to, boolean hasNext) {
        return new PageResponse<>(ids(from, to).stream().map(id -> {
            HistoryResponse history = new HistoryResponse();
            history.id = id;
            return history;
        }).collect(Collectors.toList()), hasNext);
    }

    private static List<Long> ids(long from, long to) {
        return LongStream.rangeClosed(0, from - to).mapToObj(i -> from - i).collect(Collectors.toList());
    }
}
