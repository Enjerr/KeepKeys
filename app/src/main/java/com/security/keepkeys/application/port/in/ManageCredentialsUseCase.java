package com.security.keepkeys.application.port.in;

import com.security.keepkeys.domain.model.CredentialEntry;

import java.util.List;
import java.util.Optional;

/**
 * Inbound Port describing the core use cases exposed by the KeepKeys vault.
 */
public interface ManageCredentialsUseCase {

    CredentialEntry saveCredential(CredentialEntry entry);

    List<CredentialEntry> listCredentials();

    Optional<CredentialEntry> findCredentialById(String id);

    boolean removeCredential(String id);
}
