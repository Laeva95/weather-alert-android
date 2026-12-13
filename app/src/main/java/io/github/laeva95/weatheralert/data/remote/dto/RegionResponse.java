package io.github.laeva95.weatheralert.data.remote.dto;

/** 지역 응답 중 앱이 쓰는 값. 이름은 행정구역 개편으로 바뀔 수 있으므로 저장할 때는 항상 id를 쓴다. */
public final class RegionResponse {

    public final long id;
    /** 시/도 (예: 경기도) */
    public final String sido;
    /** 시/군/구 (예: 수원시 팔달구). 세종은 sido와 같다. */
    public final String sigungu;
    /** 화면에 보여 줄 전체 이름 */
    public final String fullName;
    /** 지역을 대표하는 지점. 현재 위치에서 가까운 지역을 찾는 데 쓴다. */
    public final double latitude;
    public final double longitude;

    public RegionResponse(long id, String sido, String sigungu, String fullName, double latitude, double longitude) {
        this.id = id;
        this.sido = sido;
        this.sigungu = sigungu;
        this.fullName = fullName;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
