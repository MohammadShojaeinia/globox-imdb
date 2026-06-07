package com.globox.imdb.model.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PageResponse<T> {
    private int totalPages;
    private int totalElements;
    private List<T> content;

    public PageResponse(int page, int size, List<T> items) {
        this.totalPages = page;
        this.totalElements = size;
        this.content = items;
    }
}
