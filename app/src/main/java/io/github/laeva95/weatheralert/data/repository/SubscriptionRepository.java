package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.remote.SubscriptionApi;
import io.github.laeva95.weatheralert.data.remote.dto.EnabledRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

import java.util.List;

/** 내 알림 조회, 등록, 수정, 켜기/끄기, 삭제 */
public final class SubscriptionRepository {

    private final SubscriptionApi api;
    private final ApiExecutor executor;

    public SubscriptionRepository(@NonNull SubscriptionApi api, @NonNull ApiExecutor executor) {
        this.api = api;
        this.executor = executor;
    }

    public void getAll(@NonNull ResultCallback<List<SubscriptionResponse>> callback) {
        executor.execute(api.list(), callback);
    }

    public void get(long id, @NonNull ResultCallback<SubscriptionResponse> callback) {
        executor.execute(api.get(id), callback);
    }

    public void create(@NonNull SubscriptionRequest request, @NonNull ResultCallback<SubscriptionResponse> callback) {
        executor.execute(api.create(request), callback);
    }

    public void update(long id, @NonNull SubscriptionRequest request,
                       @NonNull ResultCallback<SubscriptionResponse> callback) {
        executor.execute(api.update(id, request), callback);
    }

    public void changeEnabled(long id, boolean enabled, @NonNull ResultCallback<SubscriptionResponse> callback) {
        executor.execute(api.changeEnabled(id, new EnabledRequest(enabled)), callback);
    }

    public void delete(long id, @NonNull ResultCallback<Void> callback) {
        executor.execute(api.delete(id), callback);
    }
}
