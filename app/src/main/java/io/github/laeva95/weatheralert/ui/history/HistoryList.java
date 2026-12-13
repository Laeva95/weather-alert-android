package io.github.laeva95.weatheralert.ui.history;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.data.error.ApiError;
import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;

import java.util.List;

/** 화면에 보이는 이력과, 맨 아래 줄(다음 페이지)의 상태 */
public final class HistoryList {

    @NonNull
    public final List<HistoryResponse> items;
    /** 다음 페이지를 불러오는 중 */
    public final boolean loadingMore;
    /** 다음 페이지를 불러오지 못한 이유. 실패하지 않았으면 null */
    @Nullable
    public final ApiError moreError;

    HistoryList(@NonNull List<HistoryResponse> items, boolean loadingMore, @Nullable ApiError moreError) {
        this.items = items;
        this.loadingMore = loadingMore;
        this.moreError = moreError;
    }
}
