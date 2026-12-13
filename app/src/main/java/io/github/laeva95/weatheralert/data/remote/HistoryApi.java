package io.github.laeva95.weatheralert.data.remote;

import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;
import io.github.laeva95.weatheralert.data.remote.dto.PageResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** 발송 이력. 로그인이 필요하다. 서버는 최근 30일만 보관한다. */
public interface HistoryApi {

    /** 최신순. page는 0부터 */
    @GET("api/v1/notifications")
    Call<PageResponse<HistoryResponse>> list(@Query("page") int page, @Query("size") int size);
}
