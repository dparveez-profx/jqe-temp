package com.example.csvqueryengine.model;

import java.time.Instant;
import java.util.Set;

public record ApiKey(
        String id,
        String key,
        String owner,
        Set<String> policyNames,
        boolean active,
        Instant createdAt
) {
    public ApiKey {
        if (policyNames == null) {
            policyNames = Set.of();
        }
    }

    public ApiKey withPolicies(Set<String> newPolicyNames) {
        return new ApiKey(id, key, owner, newPolicyNames, active, createdAt);
    }

    public ApiKey withActive(boolean newActive) {
        return new ApiKey(id, key, owner, policyNames, newActive, createdAt);
    }
}
