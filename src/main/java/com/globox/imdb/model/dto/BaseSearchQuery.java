package com.globox.imdb.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BaseSearchQuery {
    @Min(value = 0, message = "page may not be less than zero")
    protected int page = 0;
    @Min(value = 1, message = "size may not be less than 1")
    @Max(value = 100, message = "size may not be more than 100")
    protected int size = 10;
}
