package com.security.keepkeys.datosLocal;

import android.content.Context;

import com.security.keepkeys.application.port.in.ManageCredentialsUseCase;
import com.security.keepkeys.application.service.CredentialVaultService;
import com.security.keepkeys.domain.model.CredentialEntry;
import com.security.keepkeys.infrastructure.persistence.xml.XmlCredentialRepositoryAdapter;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Legacy facade kept for backwards compatibility with the original {@code AccesoXML} API.
 * Fixes the original switch fall-through bug (missing {@code break;}) and delegates
 * persistence to {@link XmlCredentialRepositoryAdapter} via {@link CredentialVaultService}.
 *
 * @deprecated Use {@link ManageCredentialsUseCase} and {@link CredentialVaultService} directly.
 */
@Deprecated
public class AccesoXML {

    public static final int WRITE = 0;
    public static final int READ = 1;

    private final ManageCredentialsUseCase vaultUseCase;
    private List<CredentialEntry> lastReadEntries = Collections.emptyList();

    public AccesoXML(int accessType, Context context) {
        Objects.requireNonNull(context, "context must not be null");
        this.vaultUseCase = new CredentialVaultService(new XmlCredentialRepositoryAdapter(context));
        execute(accessType);
    }

    private void execute(int accessType) {
        switch (accessType) {
            case WRITE:
                vaultUseCase.saveCredential(
                        CredentialEntry.of("default", "Usuario1", "Usuario1", "")
                );
                break;
            case READ:
                lastReadEntries = vaultUseCase.listCredentials();
                break;
            default:
                throw new IllegalArgumentException("Unsupported accessType: " + accessType);
        }
    }

    public List<CredentialEntry> getLastReadEntries() {
        return lastReadEntries;
    }
}
