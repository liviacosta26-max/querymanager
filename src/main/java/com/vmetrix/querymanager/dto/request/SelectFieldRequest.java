package com.vmetrix.querymanager.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SelectFieldRequest {

    @NotBlank(message = "entity is required in select field")
    private String entity;

    @NotBlank(message = "field is required in select field")
    private String field;

    /** Optional SQL alias for this column in the result set. */
    private String alias;
}
