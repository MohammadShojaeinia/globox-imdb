package com.globox.imdb.middleware;

import com.globox.imdb.service.RequestMetricService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.GenericFilterBean;

import java.io.IOException;

@Component
@Order(1)
@RequiredArgsConstructor
public class RequestCountFilter extends GenericFilterBean {
    private final RequestMetricService requestMetricService;

    @Override
    public void doFilter(
            ServletRequest request, ServletResponse response, FilterChain filterChain
    ) throws IOException, ServletException {
        this.requestMetricService.increment();
        filterChain.doFilter(request, response);
    }
}
