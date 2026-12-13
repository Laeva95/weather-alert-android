package io.github.laeva95.weatheralert.ui.region;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import org.junit.Test;

import java.util.List;

/** 지역을 시/도로 묶는 규칙 */
public class RegionGroupsTest {

    private static final RegionResponse GANGNAM = region(2, "서울특별시", "강남구");
    private static final RegionResponse JONGNO = region(1, "서울특별시", "종로구");
    private static final RegionResponse PALDAL = region(9, "경기도", "수원시 팔달구");
    private static final RegionResponse SEJONG =
            new RegionResponse(50, "세종특별자치시", "세종특별자치시", "세종특별자치시", 0, 0);

    @Test
    public void 서버가_준_순서를_유지한다() {
        RegionGroups groups = new RegionGroups(List.of(GANGNAM, JONGNO, SEJONG, PALDAL));

        assertEquals(List.of("서울특별시", "세종특별자치시", "경기도"), groups.sidos());
        assertEquals(List.of(GANGNAM, JONGNO), groups.in("서울특별시"));
    }

    @Test
    public void 같은_시도가_떨어져_있어도_하나로_묶는다() {
        RegionGroups groups = new RegionGroups(List.of(GANGNAM, PALDAL, JONGNO));

        assertEquals(List.of("서울특별시", "경기도"), groups.sidos());
        assertEquals(List.of(GANGNAM, JONGNO), groups.in("서울특별시"));
    }

    @Test
    public void 지금_지역의_시도를_찾는다() {
        RegionGroups groups = new RegionGroups(List.of(GANGNAM, PALDAL));

        assertEquals("경기도", groups.sidoOf(9L));
        assertNull(groups.sidoOf(999L));
        assertNull(groups.sidoOf(null));
    }

    @Test
    public void 목록이_비었거나_없는_시도면_빈_목록이다() {
        RegionGroups groups = new RegionGroups(List.of());

        assertTrue(groups.sidos().isEmpty());
        assertTrue(groups.in("서울특별시").isEmpty());
        assertTrue(groups.in(null).isEmpty());
    }

    private static RegionResponse region(long id, String sido, String sigungu) {
        return new RegionResponse(id, sido, sigungu, sido + " " + sigungu, 0, 0);
    }
}
