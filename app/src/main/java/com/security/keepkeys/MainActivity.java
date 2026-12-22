package com.security.keepkeys;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.security.keepkeys.application.port.in.ManageCredentialsUseCase;
import com.security.keepkeys.application.service.CredentialVaultService;
import com.security.keepkeys.infrastructure.persistence.xml.XmlCredentialRepositoryAdapter;

/**
 * Entry point and composition root wiring the hexagonal adapters into the UI layer.
 */
public class MainActivity extends AppCompatActivity {

    private ManageCredentialsUseCase credentialsUseCase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        this.credentialsUseCase = new CredentialVaultService(
                new XmlCredentialRepositoryAdapter(this)
        );
    }

    protected ManageCredentialsUseCase getCredentialsUseCase() {
        return credentialsUseCase;
    }
}
