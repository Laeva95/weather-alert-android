package io.github.laeva95.weatheralert.data.location;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import org.junit.Test;

import java.util.List;

public class NearestRegionTest {

    private static final RegionResponse JONGNO =
            new RegionResponse(1, "서울특별시", "종로구", "서울특별시 종로구", 37.5735, 126.9790);
    private static final RegionResponse GANGNAM =
            new RegionResponse(2, "서울특별시", "강남구", "서울특별시 강남구", 37.5172, 127.0473);
    private static final RegionResponse BUSAN =
            new RegionResponse(3, "부산광역시", "중구", "부산광역시 중구", 35.1063, 129.0323);
    private static final List<RegionResponse> REGIONS = List.of(JONGNO, GANGNAM, BUSAN);

    @Test
    public void 가장_가까운_지역을_찾는다() {
        assertSame(GANGNAM, NearestRegion.find(REGIONS, new Coordinates(37.498, 127.028))); // 강남역
        assertSame(JONGNO, NearestRegion.find(REGIONS, new Coordinates(37.566, 126.978))); // 서울시청
        assertSame(BUSAN, NearestRegion.find(REGIONS, new Coordinates(35.158, 129.160))); // 해운대
    }

    @Test
    public void 해외이거나_지역이_없으면_null() {
        assertNull(NearestRegion.find(REGIONS, new Coordinates(35.681, 139.767))); // 도쿄
        assertNull(NearestRegion.find(List.of(), new Coordinates(37.498, 127.028)));
    }

    @Test
    public void 거리를_킬로미터로_계산한다() {
        Coordinates here = new Coordinates(37, 127);
        assertEquals(0, NearestRegion.distanceKm(here, 37, 127), 0.001);
        assertEquals(111.2, NearestRegion.distanceKm(here, 38, 127), 0.1); // 위도 1도
        assertEquals(88.8, NearestRegion.distanceKm(here, 37, 128), 0.1); // 경도 1도는 북쪽으로 갈수록 짧다
    }
}
