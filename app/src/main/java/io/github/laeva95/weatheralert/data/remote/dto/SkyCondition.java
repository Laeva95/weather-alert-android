package io.github.laeva95.weatheralert.data.remote.dto;

/** 하늘 상태. 앱이 모르는 값이 오면 Gson이 null로 바꾼다. */
public enum SkyCondition {
    CLEAR, MOSTLY_CLOUDY, CLOUDY, UNKNOWN
}
