# Spec Delta

## ADDED Requirements

### Requirement: Signature upload exposes typed signed objects and failures
The signature upload operation SHALL accept signed device keys and cross-signing keys, indexed by user ID and then by device ID or cross-signing public key. It SHALL return failures as public model values carrying the Matrix error code and message.

#### Scenario: Application uploads signed keys
- **WHEN** an application uploads a signed device key and a signed cross-signing key
- **THEN** the request body contains each complete signed object under its user ID and identifier

#### Scenario: Homeserver rejects one signature
- **WHEN** the response reports a failure for one signed object
- **THEN** the application reads its error code and message without using an internal SDK type

#### Scenario: Homeserver reports no failures
- **WHEN** the response has no `failures` property
- **THEN** the operation returns an empty map

### Requirement: To-device messages take event contents
The to-device operation SHALL accept one event content per recipient device, including the `*` device ID. It MUST reject, before sending a request, a content whose event type differs from the requested event type.

#### Scenario: Application sends a typed content
- **WHEN** an application sends a room key request content to a device
- **THEN** the request body holds that content under the recipient user ID and device ID

#### Scenario: Content type differs from the requested type
- **WHEN** a content of another event type is passed
- **THEN** the operation fails with an illegal argument error and sends no request
