package com.example.csvqueryengine.dto;

import com.example.csvqueryengine.model.ApiKey;

import java.time.Instant;
import java.util.Set;

public record ApiKeyResponse(
        String id,
        String key,
        String owner,
        Set<String> policyNames,
        boolean active,
        Instant createdAt
) {
    public static ApiKeyResponse from(ApiKey apiKey) {
        return new ApiKeyResponse(
                apiKey.id(),
                apiKey.key(),
                apiKey.owner(),
                apiKey.policyNames(),
                apiKey.active(),
                apiKey.createdAt()
        );
    }
}
