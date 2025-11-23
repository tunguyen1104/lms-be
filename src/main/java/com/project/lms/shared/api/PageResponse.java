package com.project.lms.shared.api;

import lombok.Builder;
import lombok.Getter;

import java.io.Serializable;

@Getter
@Builder
public class PageResponse<T> implements Serializable {
    private int pageNumber;
    private int pageSize;
    private int totalPage;
    private long totalElements;
    private T items;
}
