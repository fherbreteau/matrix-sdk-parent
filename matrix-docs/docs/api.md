# API reference

The site publishes the Javadoc of the latest release of each module. Until the first release of a module, it publishes the Javadoc of the latest snapshot of `main`, which may change without notice:

- [`matrix-core`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-core/)
- [`matrix-model`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-model/)
- [`matrix-http-jdk`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-http-jdk/)
- [`matrix-http-okhttp`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-http-okhttp/)
- [`matrix-http-apache5`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-http-apache5/)
- [`matrix-json-jackson2`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-json-jackson2/)
- [`matrix-json-jackson3`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-json-jackson3/)
- [`matrix-json-gson`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-json-gson/)
- [`matrix-json-jsonb`](https://fherbreteau.github.io/matrix-sdk-parent/apidocs/latest/matrix-json-jsonb/)

To build the Javadoc from the repository:

```bash
./mvnw compile javadoc:javadoc
```

The public API is split between `matrix-core` (client, endpoint management, authentication, and SPIs) and `matrix-model` (Matrix data records and event contracts). The model Javadocs reference the relevant Matrix specification sections.
