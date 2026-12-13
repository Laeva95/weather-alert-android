package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.remote.HistoryApi;
import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;
import io.github.laeva95.weatheralert.data.remote.dto.PageResponse;

/** 발송 이력 조회 */
public final class HistoryRepository {

    /** 한 번에 불러오는 개수 */
    public static final int PAGE_SIZE = 20;

    private final HistoryApi api;
    private final ApiExecutor executor;

    public HistoryRepository(@NonNull HistoryApi api, @NonNull ApiExecutor executor) {
        this.api = api;
        this.executor = executor;
    }

    /** @param page 0부터 */
    public void getPage(int page, @NonNull ResultCallback<PageResponse<HistoryResponse>> callback) {
        executor.execute(api.list(page, PAGE_SIZE), callback);
    }
}
