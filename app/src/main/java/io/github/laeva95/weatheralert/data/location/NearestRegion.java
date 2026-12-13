package io.github.laeva95.weatheralert.data.location;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import java.util.List;

/**
 * 현재 위치에서 가장 가까운 지역 찾기. 지역마다 대표 지점 하나와의 거리를 비교하므로,
 * 시/군/구의 경계 근처에서는 바로 옆 지역이 나올 수 있다.
 */
public final class NearestRegion {

    private static final double EARTH_RADIUS_KM = 6371;
    /** 가장 가까운 지역도 이보다 멀면 해외에 있는 것으로 본다. */
    static final double MAX_KM = 100;

    private NearestRegion() {
    }

    @Nullable
    public static RegionResponse find(@NonNull List<RegionResponse> regions, @NonNull Coordinates here) {
        RegionResponse nearest = null;
        double nearestKm = MAX_KM;
        for (RegionResponse region : regions) {
            double km = distanceKm(here, region.latitude, region.longitude);
            if (km <= nearestKm) {
                nearest = region;
                nearestKm = km;
            }
        }
        return nearest;
    }

    /** 둥근 지구 위의 두 지점 사이 거리 (하버사인 공식) */
    static double distanceKm(Coordinates from, double latitude, double longitude) {
        double halfLat = Math.toRadians(latitude - from.latitude) / 2;
        double halfLon = Math.toRadians(longitude - from.longitude) / 2;
        double a = Math.pow(Math.sin(halfLat), 2) + Math.cos(Math.toRadians(from.latitude))
                * Math.cos(Math.toRadians(latitude)) * Math.pow(Math.sin(halfLon), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
    }
}
