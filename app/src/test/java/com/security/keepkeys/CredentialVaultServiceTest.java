package com.security.keepkeys;

import com.security.keepkeys.application.port.in.ManageCredentialsUseCase;
import com.security.keepkeys.application.service.CredentialVaultService;
import com.security.keepkeys.domain.model.CredentialEntry;
import com.security.keepkeys.infrastructure.persistence.memory.InMemoryCredentialRepositoryAdapter;

import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link CredentialVaultService} running cleanly on the JVM
 * thanks to the hexagonal port/adapter boundary.
 */
public class CredentialVaultServiceTest {

    private ManageCredentialsUseCase service;

    @Before
    public void setUp() {
        service = new CredentialVaultService(new InMemoryCredentialRepositoryAdapter());
    }

    @Test
    public void saveAndFindCredential_returnsStoredEntry() {
        CredentialEntry entry = CredentialEntry.of("github", "GitHub", "enjerr", "s3cr3t");

        service.saveCredential(entry);
        Optional<CredentialEntry> loaded = service.findCredentialById("github");

        assertTrue(loaded.isPresent());
        assertEquals("GitHub", loaded.get().getLabel());
        assertEquals("enjerr", loaded.get().getUsername());
    }

    @Test
    public void saveCredentialWithExistingId_updatesInPlace() {
        service.saveCredential(CredentialEntry.of("mail", "Email", "old@example.com", "old"));
        service.saveCredential(CredentialEntry.of("mail", "Email", "new@example.com", "new"));

        List<CredentialEntry> all = service.listCredentials();
        assertEquals(1, all.size());
        assertEquals("new@example.com", all.get(0).getUsername());
    }

    @Test
    public void removeCredential_deletesExistingEntry() {
        service.saveCredential(CredentialEntry.of("bank", "Bank", "user1", "pin"));

        assertTrue(service.removeCredential("bank"));
        assertFalse(service.findCredentialById("bank").isPresent());
        assertFalse(service.removeCredential("missing"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void credentialEntry_rejectsBlankId() {
        CredentialEntry.of("   ", "Label", "user", "secret");
    }

    @Test
    public void toString_masksSecretValue() {
        CredentialEntry entry = CredentialEntry.of("id1", "Service", "alice", "top-secret-pw");

        String rendered = entry.toString();
        assertFalse(rendered.contains("top-secret-pw"));
        assertTrue(rendered.contains("***"));
    }

    @Test(expected = NullPointerException.class)
    public void constructor_rejectsNullRepository() {
        new CredentialVaultService(null);
    }

    @Test(expected = NullPointerException.class)
    public void saveCredential_rejectsNullEntry() {
        service.saveCredential(null);
    }

    @Test
    public void findAndRemove_handleNullOrBlankIdsSafely() {
        assertFalse(service.findCredentialById(null).isPresent());
        assertFalse(service.findCredentialById("   ").isPresent());
        assertFalse(service.removeCredential(null));
        assertFalse(service.removeCredential("   "));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void listCredentials_returnsUnmodifiableList() {
        service.saveCredential(CredentialEntry.of("k1", "Service", "alice", "pw"));
        service.listCredentials().clear();
    }
}
