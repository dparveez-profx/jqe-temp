package com.example.csvqueryengine.dto;

import java.util.Set;

public record UpdateApiKeyRequest(
        Set<String> policyNames,
        Boolean active
) {}
