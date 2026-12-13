package io.github.laeva95.weatheralert.ui.subscription;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.data.repository.MemberRepository;
import io.github.laeva95.weatheralert.data.repository.ResultCallback;
import io.github.laeva95.weatheralert.data.repository.SubscriptionRepository;
import io.github.laeva95.weatheralert.data.repository.WeatherRepository;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 알림 등록/수정 화면의 상태. 지역 목록 → 내 정보 → (수정이면) 알림 순서로 불러온 뒤 입력칸을 보여 준다. */
public class SubscriptionFormViewModel extends ViewModel {

    /** 새로 등록할 때의 알림 id */
    static final long NEW = 0;

    private final long subscriptionId;
    private final SubscriptionRepository subscriptionRepository;
    private final WeatherRepository weatherRepository;
    private final MemberRepository memberRepository;

    private final MutableLiveData<Resource<SubscriptionInput>> input = new MutableLiveData<>();
    private final MutableLiveData<List<RegionResponse>> regions = new MutableLiveData<>();
    private final MutableLiveData<MemberResponse> member = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Integer>> inputErrors = new MutableLiveData<>();
    private final MutableLiveData<Resource<SubscriptionResponse>> result = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> verificationEmail = new MutableLiveData<>();

    public SubscriptionFormViewModel(long subscriptionId, @NonNull SubscriptionRepository subscriptionRepository,
                                     @NonNull WeatherRepository weatherRepository,
                                     @NonNull MemberRepository memberRepository) {
        this.subscriptionId = subscriptionId;
        this.subscriptionRepository = subscriptionRepository;
        this.weatherRepository = weatherRepository;
        this.memberRepository = memberRepository;
        load();
    }

    /** 입력칸에 채울 값. 성공이면 화면은 이 객체의 값을 보여 주고, 사용자가 고친 값을 여기에 바로 적는다. */
    @NonNull
    LiveData<Resource<SubscriptionInput>> getInput() {
        return input;
    }

    @NonNull
    public LiveData<List<RegionResponse>> getRegions() {
        return regions;
    }

    /** 이메일 알림을 고를 수 있는지(이메일 인증 여부) 확인하는 데 쓴다. */
    @NonNull
    public LiveData<MemberResponse> getMember() {
        return member;
    }

    @NonNull
    public LiveData<Map<String, Integer>> getInputErrors() {
        return inputErrors;
    }

    /** 저장 결과. 성공하면 목록으로 돌아간다. */
    @NonNull
    public LiveData<Resource<SubscriptionResponse>> getResult() {
        return result;
    }

    /** 인증 메일 보내기 결과 */
    @NonNull
    public LiveData<Resource<Void>> getVerificationEmail() {
        return verificationEmail;
    }

    public final void load() {
        input.setValue(Resource.loading());
        weatherRepository.getRegions(orFail(regionList -> {
            regions.setValue(regionList);
            memberRepository.getMe(orFail(me -> {
                member.setValue(me);
                if (subscriptionId == NEW) {
                    input.setValue(Resource.success(newInput(me)));
                } else {
                    subscriptionRepository.get(subscriptionId, orFail(subscription ->
                            input.setValue(Resource.success(SubscriptionInput.from(subscription)))));
                }
            }));
        }));
    }

    /** 성공하면 다음 일을 하고, 실패하면 화면 전체를 오류로 바꾼다. */
    private <T> ResultCallback<T> orFail(Consumer<T> next) {
        return response -> {
            if (response.status == Resource.Status.SUCCESS) {
                next.accept(response.data);
            } else {
                input.setValue(Resource.error(response.error));
            }
        };
    }

    /** 날씨 화면에서 마지막으로 고른 지역과, 쓸 수 있는 알림 방법을 미리 골라 둔다. */
    private SubscriptionInput newInput(MemberResponse me) {
        SubscriptionInput newInput = new SubscriptionInput();
        Long lastRegionId = weatherRepository.getLastRegionId();
        for (RegionResponse region : regions.getValue()) {
            if (lastRegionId != null && region.id == lastRegionId) {
                newInput.regionId = region.id;
            }
        }
        newInput.channel = me.emailVerified ? NotificationChannel.EMAIL : NotificationChannel.LOG;
        return newInput;
    }

    public void save() {
        Resource<SubscriptionInput> current = input.getValue();
        if (current.status != Resource.Status.SUCCESS || isLoading(result)) {
            return;
        }
        Map<String, Integer> errors = current.data.validate();
        inputErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        result.setValue(Resource.loading());
        SubscriptionRequest request = current.data.toRequest();
        if (subscriptionId == NEW) {
            subscriptionRepository.create(request, result::setValue);
        } else {
            subscriptionRepository.update(subscriptionId, request, result::setValue);
        }
    }

    public void sendVerificationEmail() {
        if (isLoading(verificationEmail)) {
            return;
        }
        verificationEmail.setValue(Resource.loading());
        memberRepository.resendVerificationEmail(response -> {
            verificationEmail.setValue(response);
            if (response.error != null && response.error.code == ErrorCode.EMAIL_ALREADY_VERIFIED) {
                refreshVerification();
            }
        });
    }

    /** 메일 앱에서 인증하고 돌아왔을 수 있으므로, 화면이 다시 보일 때 부른다. 실패하면 이전 상태를 그대로 둔다. */
    public void refreshVerification() {
        MemberResponse current = member.getValue();
        if (current == null || current.emailVerified) {
            return;
        }
        memberRepository.getMe(response -> {
            if (response.status == Resource.Status.SUCCESS) {
                member.setValue(response.data);
            }
        });
    }

    private static boolean isLoading(LiveData<? extends Resource<?>> liveData) {
        Resource<?> current = liveData.getValue();
        return current != null && current.status == Resource.Status.LOADING;
    }
}
