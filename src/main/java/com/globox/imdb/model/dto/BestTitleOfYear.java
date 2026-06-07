package com.globox.imdb.model.dto;

public record BestTitleOfYear(
        Integer year,
        String tconst,
        String primaryTitle,
        Integer numVotes,
        Double averageRating
) {
}
