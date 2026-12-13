package io.github.laeva95.weatheralert.data.remote.dto;

import java.util.List;

/** 나눠서 받는 목록의 한 페이지 */
public final class PageResponse<T> {

    public final List<T> content;
    /** 다음 페이지가 있는지 */
    public final boolean hasNext;

    public PageResponse(List<T> content, boolean hasNext) {
        this.content = content;
        this.hasNext = hasNext;
    }
}
