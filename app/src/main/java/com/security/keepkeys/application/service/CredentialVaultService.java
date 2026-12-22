package com.security.keepkeys.application.service;

import com.security.keepkeys.application.port.in.ManageCredentialsUseCase;
import com.security.keepkeys.domain.model.CredentialEntry;
import com.security.keepkeys.domain.port.out.CredentialRepositoryPort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Application service orchestrating KeepKeys credential management use cases.
 * Depends solely on domain models and outbound ports (Dependency Inversion Principle).
 */
public class CredentialVaultService implements ManageCredentialsUseCase {

    private final CredentialRepositoryPort repository;
    private final Object vaultLock = new Object();

    public CredentialVaultService(CredentialRepositoryPort repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Override
    public CredentialEntry saveCredential(CredentialEntry entry) {
        Objects.requireNonNull(entry, "entry must not be null");
        synchronized (vaultLock) {
            List<CredentialEntry> current = new ArrayList<>(repository.findAll());
            boolean updated = false;
            for (int i = 0; i < current.size(); i++) {
                if (current.get(i).getId().equals(entry.getId())) {
                    current.set(i, entry);
                    updated = true;
                    break;
                }
            }
            if (!updated) {
                current.add(entry);
            }

            repository.saveAll(current);
            return entry;
        }
    }

    @Override
    public List<CredentialEntry> listCredentials() {
        return Collections.unmodifiableList(new ArrayList<>(repository.findAll()));
    }

    @Override
    public Optional<CredentialEntry> findCredentialById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return Optional.empty();
        }
        return repository.findById(id.trim());
    }

    @Override
    public boolean removeCredential(String id) {
        if (id == null || id.trim().isEmpty()) {
            return false;
        }
        synchronized (vaultLock) {
            return repository.deleteById(id.trim());
        }
    }
}
