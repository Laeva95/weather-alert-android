package io.github.laeva95.weatheralert.ui.subscription;

import io.github.laeva95.weatheralert.FakeCall;
import io.github.laeva95.weatheralert.data.remote.SubscriptionApi;
import io.github.laeva95.weatheralert.data.remote.dto.EnabledRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

class FakeSubscriptionApi implements SubscriptionApi {

    final List<FakeCall<List<SubscriptionResponse>>> listCalls = new ArrayList<>();
    final List<FakeCall<SubscriptionResponse>> getCalls = new ArrayList<>();
    final List<FakeCall<SubscriptionResponse>> createCalls = new ArrayList<>();
    final List<FakeCall<SubscriptionResponse>> updateCalls = new ArrayList<>();
    final List<FakeCall<SubscriptionResponse>> enabledCalls = new ArrayList<>();
    final List<FakeCall<Void>> deleteCalls = new ArrayList<>();

    @Override
    public Call<List<SubscriptionResponse>> list() {
        return FakeCall.addTo(listCalls, 0, null);
    }

    @Override
    public Call<SubscriptionResponse> get(long id) {
        return FakeCall.addTo(getCalls, id, null);
    }

    @Override
    public Call<SubscriptionResponse> create(SubscriptionRequest request) {
        return FakeCall.addTo(createCalls, 0, request);
    }

    @Override
    public Call<SubscriptionResponse> update(long id, SubscriptionRequest request) {
        return FakeCall.addTo(updateCalls, id, request);
    }

    @Override
    public Call<SubscriptionResponse> changeEnabled(long id, EnabledRequest request) {
        return FakeCall.addTo(enabledCalls, id, request);
    }

    @Override
    public Call<Void> delete(long id) {
        return FakeCall.addTo(deleteCalls, id, null);
    }
}
