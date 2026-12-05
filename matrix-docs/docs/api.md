# API reference

The SDK has not yet been released, so versioned Javadoc is not published. Build Javadocs from the repository with:

```bash
./mvnw compile javadoc:javadoc
```

The public API is split between `matrix-core` (client, endpoint management, authentication, and SPIs) and `matrix-model` (Matrix data records and event contracts). The model Javadocs reference the relevant Matrix specification sections.
