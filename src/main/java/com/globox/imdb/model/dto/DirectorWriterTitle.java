package com.globox.imdb.model.dto;

public record DirectorWriterTitle(
        String tconst,
        String primaryTitle,
        String titleType,
        Integer startYear,
        String personId,
        String personName
) {
}
