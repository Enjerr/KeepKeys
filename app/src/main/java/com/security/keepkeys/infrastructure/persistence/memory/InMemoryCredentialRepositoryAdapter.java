package com.security.keepkeys.infrastructure.persistence.memory;

import com.security.keepkeys.domain.model.CredentialEntry;
import com.security.keepkeys.domain.port.out.CredentialRepositoryPort;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * In-memory adapter implementing {@link CredentialRepositoryPort} for fast,
 * deterministic JVM unit testing without Android instrumentation.
 */
public class InMemoryCredentialRepositoryAdapter implements CredentialRepositoryPort {

    private List<CredentialEntry> storage = new ArrayList<>();

    @Override
    public void saveAll(List<CredentialEntry> entries) {
        Objects.requireNonNull(entries, "entries must not be null");
        this.storage = new ArrayList<>(entries);
    }

    @Override
    public List<CredentialEntry> findAll() {
        return new ArrayList<>(storage);
    }

    @Override
    public Optional<CredentialEntry> findById(String id) {
        return storage.stream()
                .filter(entry -> entry.getId().equals(id))
                .findFirst();
    }

    @Override
    public boolean deleteById(String id) {
        return storage.removeIf(entry -> entry.getId().equals(id));
    }
}
