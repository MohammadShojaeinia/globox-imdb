package com.globox.imdb.service;

import com.globox.imdb.model.dto.BestTitleOfYear;
import com.globox.imdb.model.dto.DirectorWriterTitle;
import com.globox.imdb.model.dto.PageResponse;
import com.globox.imdb.model.dto.TitleSummary;
import com.globox.imdb.repository.ImdbQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TitleService {
    private final ImdbQueryRepository imdbQueryRepository;

    public PageResponse<DirectorWriterTitle> directorAndWriterAlive(int size, int page) {
        final List<DirectorWriterTitle> directorWriterTitles = this.imdbQueryRepository
                .findTitlesWhereDirectorIsAliveWriter(size, page * size);
        return new PageResponse<>(page, size, directorWriterTitles);
    }

    public PageResponse<TitleSummary> sharedByActors(String actor1, String actor2, int size, int page) {
        final List<TitleSummary> titleSummaries = this.imdbQueryRepository
                .findCommonTitles(actor1.trim(), actor2.trim(), size, page * size);
        return new PageResponse<>(page, size, titleSummaries);
    }

    public PageResponse<BestTitleOfYear> bestTitlesByGenrePerYear(String genre, int size, int page) {
        List<BestTitleOfYear> bestTitleOfYears = this.imdbQueryRepository
                .findBestTitlesByGenrePerYear(genre.trim().toUpperCase(Locale.ROOT), size, page * size);
        return new PageResponse<>(page, size, bestTitleOfYears);
    }
}
