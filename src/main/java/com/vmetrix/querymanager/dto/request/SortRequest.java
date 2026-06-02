package com.vmetrix.querymanager.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

@Data
public class SortRequest {

    @NotBlank(message = "entity is required in sort")
    private String entity;

    @NotBlank(message = "field is required in sort")
    private String field;

    @Pattern(regexp = "(?i)asc|desc", message = "direction must be 'asc' or 'desc'")
    private String direction = "asc";
}
