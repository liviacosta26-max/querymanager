package com.vmetrix.querymanager.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class ComparatorsResponse {

    private Map<String, List<String>> comparatorsByType;
}
