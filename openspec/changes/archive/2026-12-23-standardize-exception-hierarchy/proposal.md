# Proposal

## Why

The accepted exception architecture distinguishes transport failures, codec failures, and homeserver error responses, but current core exceptions do not consistently preserve that distinction. A uniform hierarchy lets applications handle Matrix codes and HTTP statuses predictably while preserving the rule that unsupported server features are sent and server errors surfaced.

## What Changes

- Establish `MatrixException` as the common code/message base without HTTP status and `ResponseMatrixException` as the HTTP-response branch.
- Add the agreed transport and codec error semantics, including SDK error codes where no Matrix code fits.
- Rename the UIA exception to the consistent `*MatrixException` convention and route core response handling through the hierarchy.
- Document and test the public API compatibility impact of removing status access from the base and renaming the existing public exception.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: Define the public exception hierarchy and error/status access contract.
- `http-transports`: Define that transports return HTTP error responses and use transport exceptions only for communication failures.
- `json-codecs`: Define codec exceptions for blocking serialization and parsing failures.

## Impact

Expected areas include public exception classes, core response/login handling, transport and codec contracts, Javadocs, and tests. The design explicitly accepts source and binary incompatibility before the first release; no dependencies are anticipated.
