package io.github.laeva95.weatheralert.ui.history;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiError;
import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;
import io.github.laeva95.weatheralert.data.remote.dto.PageResponse;
import io.github.laeva95.weatheralert.data.repository.HistoryRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 발송 이력의 상태. 20건씩 불러와 이어 붙인다.
 *
 * <p>보는 동안 새 이력이 생기면 서버의 페이지가 뒤로 밀려, 다음 페이지에 이미 본 이력이 다시 온다.
 * 그래서 페이지 번호를 세지 않고 "지금까지 불러온 개수"로 다음 페이지를 정하고, 겹치는 이력은 id로 거른다.
 */
public class HistoryViewModel extends ViewModel {

    private final HistoryRepository repository;
    private final MutableLiveData<Resource<HistoryList>> list = new MutableLiveData<>();
    private final MutableLiveData<Boolean> refreshing = new MutableLiveData<>(false);
    private final MutableLiveData<ApiError> refreshError = new MutableLiveData<>();

    /** 지금까지 불러온 이력 (최신순). 아직 한 번도 불러오지 못했으면 null */
    @Nullable
    private List<HistoryResponse> loaded;
    private boolean hasNext;
    private boolean loadingMore;
    @Nullable
    private ApiError moreError;
    /** 새로 고칠 때마다 커진다. 그 전에 출발한 다음 페이지 응답을 버리는 데 쓴다. */
    private int loadId;

    public HistoryViewModel(@NonNull HistoryRepository repository) {
        this.repository = repository;
    }

    @NonNull
    public LiveData<Resource<HistoryList>> getList() {
        return list;
    }

    /** 이미 있는 목록을 새로 고치는 중인지 */
    @NonNull
    public LiveData<Boolean> getRefreshing() {
        return refreshing;
    }

    /** 새로 고치지 못한 이유. 목록은 그대로 둔다. 보여 준 뒤 {@link #refreshErrorShown()}을 부른다. 없으면 null */
    @NonNull
    public LiveData<ApiError> getRefreshError() {
        return refreshError;
    }

    public void refreshErrorShown() {
        if (refreshError.getValue() != null) {
            refreshError.setValue(null);
        }
    }

    /** 최신 이력을 불러온다. 화면이 보일 때, 목록을 당겼을 때, 처음 불러오기에 실패해 다시 시도할 때 부른다. */
    public void refresh() {
        int id = ++loadId;
        loadingMore = false;
        moreError = null;
        if (loaded == null) {
            list.setValue(Resource.loading());
        } else {
            refreshing.setValue(true);
            publish();
        }
        repository.getPage(0, result -> {
            if (id != loadId) {
                return;
            }
            refreshing.setValue(false);
            if (result.status == Resource.Status.SUCCESS) {
                applyLatest(result.data);
                publish();
            } else if (loaded == null) {
                list.setValue(Resource.error(result.error));
            } else {
                refreshError.setValue(result.error);
                // 새로 고치는 동안 미뤄 둔 다음 페이지를 이어서 불러올 수 있게 알린다
                publish();
            }
        });
    }

    /** 목록의 끝에 가까워지면 부른다. 실패한 뒤에는 저절로 반복하지 않고 {@link #retryMore()}를 기다린다. */
    public void loadMore() {
        if (loaded == null || !hasNext || loadingMore || moreError != null || refreshing.getValue()) {
            return;
        }
        int id = loadId;
        loadingMore = true;
        publish();
        repository.getPage(loaded.size() / HistoryRepository.PAGE_SIZE, result -> {
            if (id != loadId) {
                return;
            }
            loadingMore = false;
            if (result.status != Resource.Status.SUCCESS) {
                moreError = result.error;
                publish();
                return;
            }
            List<HistoryResponse> added = withoutDuplicates(result.data.content, loaded);
            hasNext = result.data.hasNext;
            if (added.isEmpty() && hasNext) {
                // 그사이 새 이력이 한 페이지 넘게 쌓여 전부 이미 본 것만 왔다. 처음부터 다시 불러온다.
                refresh();
                return;
            }
            loaded = concat(loaded, added);
            publish();
        });
    }

    public void retryMore() {
        moreError = null;
        loadMore();
    }

    /** 첫 페이지가 지금 목록과 이어지면 새 이력만 앞에 붙여, 아래로 더 불러온 것과 보던 위치를 유지한다. */
    private void applyLatest(PageResponse<HistoryResponse> latest) {
        List<HistoryResponse> older = loaded == null ? List.of() : withoutDuplicates(loaded, latest.content);
        boolean connected = loaded != null && older.size() < loaded.size();
        if (latest.hasNext && connected) {
            loaded = concat(latest.content, older);
        } else {
            loaded = latest.content;
            hasNext = latest.hasNext;
        }
    }

    private void publish() {
        list.setValue(Resource.success(new HistoryList(loaded, loadingMore, moreError)));
    }

    /** items 중에서 existing에 없는 것 */
    private static List<HistoryResponse> withoutDuplicates(List<HistoryResponse> items,
                                                           List<HistoryResponse> existing) {
        Set<Long> ids = new HashSet<>();
        existing.forEach(item -> ids.add(item.id));
        List<HistoryResponse> result = new ArrayList<>();
        for (HistoryResponse item : items) {
            if (!ids.contains(item.id)) {
                result.add(item);
            }
        }
        return result;
    }

    private static List<HistoryResponse> concat(List<HistoryResponse> first, List<HistoryResponse> second) {
        List<HistoryResponse> result = new ArrayList<>(first);
        result.addAll(second);
        return result;
    }
}
