package com.globox.imdb.model.dto;

public record TitleSummary(
        String tconst,
        String primaryTitle,
        String titleType,
        Integer startYear
) {
}
