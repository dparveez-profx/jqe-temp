package com.example.csvqueryengine.dto;

import com.example.csvqueryengine.model.Policy;

import java.util.List;
import java.util.Map;

public record PolicyResponse(
        String name,
        Map<String, List<String>> tableAccess
) {
    public static PolicyResponse from(Policy policy) {
        return new PolicyResponse(policy.name(), policy.tableAccess());
    }
}
