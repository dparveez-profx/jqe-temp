package com.example.csvqueryengine.service;

import com.example.csvqueryengine.dto.CreatePolicyRequest;
import com.example.csvqueryengine.dto.UpdatePolicyRequest;
import com.example.csvqueryengine.model.Policy;
import com.example.csvqueryengine.repository.PolicyRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PolicyService {

    private final PolicyRepository repository;

    public PolicyService(PolicyRepository repository) {
        this.repository = repository;
    }

    public Policy create(CreatePolicyRequest request) {
        String name = request.name().toLowerCase().trim();
        if (repository.existsByName(name)) {
            throw new IllegalArgumentException("Policy '" + name + "' already exists");
        }
        Policy policy = new Policy(name, normalizeTableAccess(request.tableAccess()));
        repository.save(policy);
        return policy;
    }

    public Optional<Policy> findByName(String name) {
        return repository.findByName(name.toLowerCase().trim());
    }

    public List<Policy> findAll() {
        return repository.findAll();
    }

    public Optional<Policy> update(String name, UpdatePolicyRequest request) {
        String normalized = name.toLowerCase().trim();
        Policy updated = new Policy(normalized, normalizeTableAccess(request.tableAccess()));
        if (repository.update(updated)) {
            return Optional.of(updated);
        }
        return Optional.empty();
    }

    public boolean delete(String name) {
        return repository.delete(name.toLowerCase().trim());
    }

    private Map<String, List<String>> normalizeTableAccess(Map<String, List<String>> tableAccess) {
        Map<String, List<String>> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : tableAccess.entrySet()) {
            String table = entry.getKey().toLowerCase().trim();
            List<String> columns = entry.getValue().stream()
                    .map(c -> c.toLowerCase().trim())
                    .toList();
            normalized.put(table, columns);
        }
        return normalized;
    }
}
