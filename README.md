# KeepKeys — Arquitectura Hexagonal & Buenas Prácticas (Java / Android)

Modernización del proyecto Android **KeepKeys** (`com.security.keepkeys`) aplicando **Arquitectura Hexagonal (Ports & Adapters)**, principios SOLID y buenas prácticas de Java 8+ manteniendo compatibilidad con `minSdkVersion 23`.

---

## Arquitectura Hexagonal

```text
app/src/main/java/com/security/keepkeys/
├── domain/                                  # Núcleo puro Java (sin dependencias de Android)
│   ├── model/CredentialEntry.java           # Modelo inmutable con validación y enmascarado de secretos
│   ├── exception/KeyVaultException.java     # Excepción de dominio tipada
│   └── port/out/CredentialRepositoryPort.java # Puerto de salida (interfaz de persistencia)
├── application/                             # Casos de uso y orquestación
│   ├── port/in/ManageCredentialsUseCase.java  # Puerto de entrada
│   └── service/CredentialVaultService.java    # Servicio de aplicación (DIP)
├── infrastructure/                          # Adaptadores concretos (Android / XML / Memoria)
│   ├── persistence/xml/XmlCredentialRepositoryAdapter.java
│   └── persistence/memory/InMemoryCredentialRepositoryAdapter.java
├── datosLocal/AccesoXML.java                # Fachada legacy (@Deprecated) compatible hacia atrás
└── MainActivity.java                        # Composition Root (cableado de adaptadores)
```

---

## Mejoras y Bugs Corregidos

1. **Separación de responsabilidades (Hexagonal):** El dominio y los casos de uso ya no dependen de `android.content.Context` ni de `XmlSerializer`.
2. **Corrección del `switch` en `AccesoXML`:** Se añadió el `break;` faltante tras `case WRITE:` (antes siempre caía en `READ`).
3. **Implementación real de lectura XML (`XmlPullParser`):** `leerXML()` estaba vacío; ahora `XmlCredentialRepositoryAdapter` serializa y deserializa correctamente en **UTF-8**.
4. **Cierre seguro de recursos:** Uso de `try-with-resources` en `OutputStreamWriter` e `InputStream` para evitar fugas de memoria/descriptores ante excepciones.
5. **Seguridad y limpieza:**
   - `CredentialEntry.toString()` enmascara el secreto como `***`.
   - Eliminados imports sin usar (`Activity`, `Application`) y números mágicos.
   - `Optional<CredentialEntry>` para búsquedas sin `null`.
6. **Tests unitarios JVM (`JUnit 4`):** Añadido `CredentialVaultServiceTest` usando `InMemoryCredentialRepositoryAdapter`.

---

## Próximos Pasos Recomendados (Seguridad)

- Sustituir `XmlCredentialRepositoryAdapter` por un adaptador cifrado con **Android Jetpack Security (`EncryptedFile` + Android Keystore AES-256-GCM)** sin modificar `domain/` ni `application/`.
- Construir la UI (`RecyclerView` + `ViewModel`) consumiendo exclusivamente `ManageCredentialsUseCase`.

---

## Autores

- **Daniel Rueda Lao** ([@DanielRuedaLao](https://github.com/DanielRuedaLao))
- **Enmanuel Jesús Ramos Rozalén** ([@Enjerr](https://github.com/Enjerr))
