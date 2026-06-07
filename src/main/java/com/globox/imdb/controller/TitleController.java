package com.globox.imdb.controller;

import com.globox.imdb.model.dto.*;
import com.globox.imdb.service.TitleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/title")
@RequiredArgsConstructor
public class TitleController {
    private final TitleService titleService;

    @GetMapping("/director-writer-alive")
    public PageResponse<DirectorWriterTitle> directorAndWriterAlive(@Valid BaseSearchQuery baseSearchQuery) {
        return this.titleService.directorAndWriterAlive(baseSearchQuery.getSize(), baseSearchQuery.getPage());
    }

    @GetMapping("/shared-by-actors")
    public PageResponse<TitleSummary> sharedByActors(
            @RequestParam @NotBlank String actor1,
            @RequestParam @NotBlank String actor2,
            @Valid BaseSearchQuery baseSearchQuery
    ) {
        return this.titleService.sharedByActors(actor1, actor2, baseSearchQuery.getSize(), baseSearchQuery.getPage());
    }

    @GetMapping("/best-by-genre")
    public PageResponse<BestTitleOfYear> bestTitlesByGenrePerYear(
            @RequestParam @NotBlank String genre,
            @Valid BaseSearchQuery baseSearchQuery
    ) {
        return this.titleService.bestTitlesByGenrePerYear(genre, baseSearchQuery.getSize(), baseSearchQuery.getPage());
    }
}
