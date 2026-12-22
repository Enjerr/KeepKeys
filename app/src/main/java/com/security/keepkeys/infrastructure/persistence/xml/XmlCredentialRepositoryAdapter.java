package com.security.keepkeys.infrastructure.persistence.xml;

import android.content.Context;
import android.util.Log;
import android.util.Xml;

import com.security.keepkeys.domain.exception.KeyVaultException;
import com.security.keepkeys.domain.model.CredentialEntry;
import com.security.keepkeys.domain.port.out.CredentialRepositoryPort;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Android XML persistence adapter implementing {@link CredentialRepositoryPort}.
 *
 * <p>Hardening applied:
 * <ul>
 *   <li>Atomic writes via temp file + rename to prevent vault corruption on crash.</li>
 *   <li>{@link StringBuilder} accumulation across fragmented {@code XmlPullParser.TEXT} events.</li>
 *   <li>Synchronized file access to avoid concurrent read/write races.</li>
 * </ul>
 * </p>
 *
 * <p>Security note: For production releases, wrap or replace this adapter with
 * Android Jetpack Security ({@code EncryptedFile} + Android Keystore AES-256-GCM).</p>
 */
public class XmlCredentialRepositoryAdapter implements CredentialRepositoryPort {

    private static final String TAG = "KeepKeysXmlAdapter";
    private static final String DEFAULT_FILE_NAME = "datos.xml";
    private static final String TAG_VAULT = "credentials";
    private static final String TAG_ENTRY = "credential";
    private static final String TAG_ID = "id";
    private static final String TAG_LABEL = "label";
    private static final String TAG_USERNAME = "username";
    private static final String TAG_SECRET = "secret";
    private static final String TAG_UPDATED_AT = "updatedAt";

    private final Context appContext;
    private final String fileName;
    private final Object fileLock = new Object();

    public XmlCredentialRepositoryAdapter(Context context) {
        this(context, DEFAULT_FILE_NAME);
    }

    public XmlCredentialRepositoryAdapter(Context context, String fileName) {
        this.appContext = Objects.requireNonNull(context, "context must not be null")
                .getApplicationContext();
        this.fileName = Objects.requireNonNull(fileName, "fileName must not be null");
    }

    @Override
    public void saveAll(List<CredentialEntry> entries) {
        Objects.requireNonNull(entries, "entries must not be null");
        synchronized (fileLock) {
            File targetFile = new File(appContext.getFilesDir(), fileName);
            File tempFile = new File(appContext.getFilesDir(), fileName + ".tmp");

            try (FileOutputStream fos = new FileOutputStream(tempFile);
                 OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                XmlSerializer serializer = Xml.newSerializer();
                serializer.setOutput(writer);
                serializer.startDocument(StandardCharsets.UTF_8.name(), Boolean.TRUE);
                serializer.startTag("", TAG_VAULT);

                for (CredentialEntry entry : entries) {
                    serializer.startTag("", TAG_ENTRY);
                    writeTag(serializer, TAG_ID, entry.getId());
                    writeTag(serializer, TAG_LABEL, entry.getLabel());
                    writeTag(serializer, TAG_USERNAME, entry.getUsername());
                    writeTag(serializer, TAG_SECRET, entry.getSecret());
                    writeTag(serializer, TAG_UPDATED_AT, String.valueOf(entry.getUpdatedAtEpochMillis()));
                    serializer.endTag("", TAG_ENTRY);
                }

                serializer.endTag("", TAG_VAULT);
                serializer.endDocument();
                writer.flush();
                fos.getFD().sync();
            } catch (IOException e) {
                deleteTempQuietly(tempFile);
                Log.e(TAG, "Error writing credentials XML: " + fileName, e);
                throw new KeyVaultException("Failed to persist credentials to XML", e);
            }

            if (!tempFile.renameTo(targetFile)) {
                deleteTempQuietly(tempFile);
                throw new KeyVaultException("Failed to atomically replace vault file: " + fileName);
            }
        }
    }

    @Override
    public List<CredentialEntry> findAll() {
        synchronized (fileLock) {
            List<CredentialEntry> entries = new ArrayList<>();
            File targetFile = new File(appContext.getFilesDir(), fileName);

            try (InputStream input = new FileInputStream(targetFile)) {
                XmlPullParser parser = Xml.newPullParser();
                parser.setInput(input, StandardCharsets.UTF_8.name());

                int eventType = parser.getEventType();
                String id = null;
                String label = null;
                String username = null;
                String secret = "";
                long updatedAt = 0L;
                StringBuilder textBuffer = new StringBuilder();

                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG) {
                        textBuffer.setLength(0);
                        if (TAG_ENTRY.equals(parser.getName())) {
                            id = null;
                            label = null;
                            username = null;
                            secret = "";
                            updatedAt = System.currentTimeMillis();
                        }
                    } else if (eventType == XmlPullParser.TEXT) {
                        textBuffer.append(parser.getText());
                    } else if (eventType == XmlPullParser.END_TAG) {
                        String tagName = parser.getName();
                        String text = textBuffer.toString();
                        switch (tagName) {
                            case TAG_ID:
                                id = text;
                                break;
                            case TAG_LABEL:
                                label = text;
                                break;
                            case TAG_USERNAME:
                                username = text;
                                break;
                            case TAG_SECRET:
                                secret = text;
                                break;
                            case TAG_UPDATED_AT:
                                updatedAt = parseLongSafe(text, updatedAt);
                                break;
                            case TAG_ENTRY:
                                if (id != null && label != null && username != null) {
                                    entries.add(new CredentialEntry(id, label, username, secret, updatedAt));
                                }
                                break;
                            default:
                                break;
                        }
                        textBuffer.setLength(0);
                    }
                    eventType = parser.next();
                }
            } catch (FileNotFoundException e) {
                // First launch: no vault file exists yet.
                return entries;
            } catch (IOException | XmlPullParserException e) {
                Log.e(TAG, "Error reading credentials XML: " + fileName, e);
                throw new KeyVaultException("Failed to read credentials from XML", e);
            }
            return entries;
        }
    }

    @Override
    public Optional<CredentialEntry> findById(String id) {
        return findAll().stream()
                .filter(entry -> entry.getId().equals(id))
                .findFirst();
    }

    @Override
    public boolean deleteById(String id) {
        synchronized (fileLock) {
            List<CredentialEntry> current = findAll();
            boolean removed = current.removeIf(entry -> entry.getId().equals(id));
            if (removed) {
                saveAll(current);
            }
            return removed;
        }
    }

    private void writeTag(XmlSerializer serializer, String tag, String value) throws IOException {
        serializer.startTag("", tag);
        serializer.text(value);
        serializer.endTag("", tag);
    }

    private long parseLongSafe(String raw, long fallback) {
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void deleteTempQuietly(File tempFile) {
        if (tempFile.exists() && !tempFile.delete()) {
            Log.w(TAG, "Could not remove temporary vault file: " + tempFile.getName());
        }
    }
}
