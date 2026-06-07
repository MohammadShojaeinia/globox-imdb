package com.globox.imdb.controller;

import com.globox.imdb.model.dto.RequestCountResponse;
import com.globox.imdb.service.RequestMetricService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/request")
@RequiredArgsConstructor
public class MetricsController {
    private final RequestMetricService requestMetricService;

    @GetMapping("/count")
    public RequestCountResponse count() {
        return this.requestMetricService.total();
    }
}
