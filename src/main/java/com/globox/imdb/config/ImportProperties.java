package com.globox.imdb.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "imdb.import")
public class ImportProperties {
    private boolean enabled;
    private String sourcePath;
    private int batchSize;
    private boolean recreate;
}
