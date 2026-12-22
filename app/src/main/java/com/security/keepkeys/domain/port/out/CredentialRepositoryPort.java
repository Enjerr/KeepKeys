package com.security.keepkeys.domain.port.out;

import com.security.keepkeys.domain.model.CredentialEntry;

import java.util.List;
import java.util.Optional;

/**
 * Outbound Port defining credential persistence operations independent of storage technology
 * (XML, SQLite/Room, EncryptedFile, remote API, or in-memory test double).
 */
public interface CredentialRepositoryPort {

    void saveAll(List<CredentialEntry> entries);

    List<CredentialEntry> findAll();

    Optional<CredentialEntry> findById(String id);

    boolean deleteById(String id);
}
