package com.example.csvqueryengine.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Set;

public record CreateApiKeyRequest(
        @NotBlank(message = "owner must not be blank")
        String owner,
        Set<String> policyNames
) {
    public CreateApiKeyRequest {
        if (policyNames == null) {
            policyNames = Set.of();
        }
    }
}
