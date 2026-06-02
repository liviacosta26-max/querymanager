package com.vmetrix.querymanager.dto.request;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;

@Data
public class QueryRequest {

    @NotEmpty(message = "At least one field must be selected")
    @Valid
    private List<SelectFieldRequest> select = new ArrayList<>();

    /** Root filter node — optional. If absent, no WHERE clause is generated. */
    @Valid
    private FilterNodeRequest filters;

    @Valid
    private List<SortRequest> sorting = new ArrayList<>();

    @Min(value = 1, message = "maxResults must be at least 1")
    @Max(value = 5000, message = "maxResults cannot exceed 5000")
    private Integer maxResults = 500;
}
