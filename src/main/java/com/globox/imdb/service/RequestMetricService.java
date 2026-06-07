package com.globox.imdb.service;

import com.globox.imdb.model.dto.RequestCountResponse;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

@Service
public class RequestMetricService {
    private final AtomicLong totalRequests = new AtomicLong();

    public void increment() {
        this.totalRequests.incrementAndGet();
    }

    public RequestCountResponse total() {
        return new RequestCountResponse(this.totalRequests.get());
    }
}
