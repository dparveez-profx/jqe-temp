package com.example.csvqueryengine.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record UpdatePolicyRequest(
        @NotNull(message = "tableAccess must not be null")
        Map<String, List<String>> tableAccess
) {}
