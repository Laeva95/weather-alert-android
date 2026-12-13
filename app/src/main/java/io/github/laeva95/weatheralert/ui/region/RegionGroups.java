package io.github.laeva95.weatheralert.ui.region;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 지역 목록을 시/도로 묶는다. 순서는 서버가 준 그대로 둔다. */
final class RegionGroups {

    private final Map<String, List<RegionResponse>> bySido = new LinkedHashMap<>(); // 넣은 순서를 기억한다

    RegionGroups(@NonNull List<RegionResponse> regions) {
        for (RegionResponse region : regions) {
            bySido.computeIfAbsent(region.sido, sido -> new ArrayList<>()).add(region);
        }
    }

    @NonNull
    List<String> sidos() {
        return List.copyOf(bySido.keySet());
    }

    /** 시/도 하나의 지역들. 없는 시/도면 빈 목록 */
    @NonNull
    List<RegionResponse> in(@Nullable String sido) {
        return bySido.getOrDefault(sido, List.of());
    }

    /** 지역이 속한 시/도. 고른 지역이 없거나 목록에 없으면 null */
    @Nullable
    String sidoOf(@Nullable Long regionId) {
        for (List<RegionResponse> regions : bySido.values()) {
            for (RegionResponse region : regions) {
                if (regionId != null && region.id == regionId) {
                    return region.sido;
                }
            }
        }
        return null;
    }
}
