package io.github.laeva95.weatheralert.ui.subscription;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiError;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;
import io.github.laeva95.weatheralert.data.repository.SubscriptionRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 내 알림 목록의 상태 */
public class SubscriptionsViewModel extends ViewModel {

    private final SubscriptionRepository repository;
    private final MutableLiveData<Resource<List<SubscriptionItem>>> items = new MutableLiveData<>();
    private final MutableLiveData<ApiError> actionError = new MutableLiveData<>();

    /** 마지막으로 아는 목록. 아직 한 번도 불러오지 못했으면 null */
    @Nullable
    private List<SubscriptionResponse> loaded;
    private final Set<Long> busyIds = new HashSet<>();
    /** 목록을 불러오거나 알림을 바꿀 때마다 커진다. 바꾸기 전에 출발한 목록 응답이 늦게 와서 되돌리는 것을 막는다. */
    private int loadId;

    public SubscriptionsViewModel(@NonNull SubscriptionRepository repository) {
        this.repository = repository;
    }

    @NonNull
    public LiveData<Resource<List<SubscriptionItem>>> getItems() {
        return items;
    }

    /** 목록은 그대로 두고 잠깐 알려 줄 오류. 보여 준 뒤 {@link #actionErrorShown()}을 부른다. 없으면 null */
    @NonNull
    public LiveData<ApiError> getActionError() {
        return actionError;
    }

    /** 화면이 회전했을 때 같은 오류를 다시 보여 주지 않게 지운다. */
    public void actionErrorShown() {
        if (actionError.getValue() != null) {
            actionError.setValue(null);
        }
    }

    /** 화면이 보일 때마다 부른다. 이미 목록이 있으면 그대로 보여 주면서 조용히 새로 고친다. */
    public void load() {
        if (loaded == null) {
            items.setValue(Resource.loading());
        }
        int id = ++loadId;
        repository.getAll(result -> {
            if (id != loadId) {
                return;
            }
            if (result.status == Resource.Status.SUCCESS) {
                loaded = new ArrayList<>(result.data);
                publish();
            } else if (loaded == null) {
                items.setValue(Resource.error(result.error));
            } else {
                actionError.setValue(result.error);
            }
        });
    }

    /** 응답을 기다리지 않고 화면부터 바꾸고, 실패하면 되돌린다. */
    public void changeEnabled(long id, boolean enabled) {
        if (!start(id)) {
            return;
        }
        replace(id, find(id).withEnabled(enabled));
        publish();
        repository.changeEnabled(id, enabled, result -> {
            finish(id);
            SubscriptionResponse current = find(id);
            if (result.status == Resource.Status.SUCCESS) {
                replace(id, result.data);
            } else if (isGone(result.error)) {
                replace(id, null);
                actionError.setValue(result.error);
            } else {
                replace(id, current == null ? null : current.withEnabled(!enabled));
                actionError.setValue(result.error);
            }
            publish();
        });
    }

    public void delete(long id) {
        if (!start(id)) {
            return;
        }
        publish();
        repository.delete(id, result -> {
            finish(id);
            // 다른 곳(웹)에서 이미 지웠어도 원하던 결과이므로 성공으로 본다
            if (result.status == Resource.Status.SUCCESS || isGone(result.error)) {
                replace(id, null);
            } else {
                actionError.setValue(result.error);
            }
            publish();
        });
    }

    private boolean start(long id) {
        if (find(id) == null || !busyIds.add(id)) {
            return false;
        }
        loadId++;
        return true;
    }

    private void finish(long id) {
        busyIds.remove(id);
        loadId++;
    }

    @Nullable
    private SubscriptionResponse find(long id) {
        if (loaded != null) {
            for (SubscriptionResponse subscription : loaded) {
                if (subscription.id == id) {
                    return subscription;
                }
            }
        }
        return null;
    }

    /** @param value null이면 목록에서 뺀다 */
    private void replace(long id, @Nullable SubscriptionResponse value) {
        if (value == null) {
            loaded.removeIf(subscription -> subscription.id == id);
        } else {
            loaded.replaceAll(subscription -> subscription.id == id ? value : subscription);
        }
    }

    private void publish() {
        items.setValue(Resource.success(loaded.stream()
                .map(subscription -> new SubscriptionItem(subscription, busyIds.contains(subscription.id)))
                .collect(Collectors.toList())));
    }

    private static boolean isGone(ApiError error) {
        return error.code == ErrorCode.SUBSCRIPTION_NOT_FOUND;
    }
}
