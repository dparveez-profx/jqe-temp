package com.example.csvqueryengine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record CreatePolicyRequest(
        @NotBlank(message = "name must not be blank")
        String name,

        @NotNull(message = "tableAccess must not be null")
        Map<String, List<String>> tableAccess
) {}
