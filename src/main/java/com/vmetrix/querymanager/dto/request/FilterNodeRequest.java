package com.vmetrix.querymanager.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FilterNodeRequest {

    // ---- Group node fields ----
    /** "AND" or "OR" — present only for group nodes. */
    private String operator;

    /** Child conditions — present only for group nodes. */
    private List<FilterNodeRequest> conditions;

    // ---- Leaf node fields ----
    private String entity;
    private String field;
    private String comparator;

    /**
     * Filter value. Can be:
     *   - a single scalar (String, Number)
     *   - a List  (for IN / NOT_IN)
     *   - a List of two elements (for BETWEEN)
     *   - null   (for IS_NULL / IS_NOT_NULL)
     */
    private Object value;

    public boolean isGroup() {
        return operator != null && conditions != null;
    }

    public boolean isLeaf() {
        return entity != null && field != null && comparator != null;
    }
}
