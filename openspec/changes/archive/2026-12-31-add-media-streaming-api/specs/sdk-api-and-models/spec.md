# Spec Delta

## ADDED Requirements

### Requirement: Applications can transfer media as streams
The client SHALL upload media from a caller stream and return downloads and thumbnails as a closeable stream, without holding the whole body in memory, keeping authentication, identity assertion and the choice between authenticated and deprecated media endpoints.

#### Scenario: Large download
- **WHEN** the application downloads a large file
- **THEN** the content is read incrementally and closing the result releases the connection

#### Scenario: Upload from a stream
- **WHEN** the application uploads a stream with its length
- **THEN** the body is sent once and the caller's stream stays open

#### Scenario: Transport cannot stream
- **WHEN** the configured transport does not support streaming
- **THEN** the operation fails with a documented SDK exception before sending

### Requirement: Downloads can bound the wait for pending media
Download and thumbnail operations SHALL let the application set `timeout_ms`, the time the server waits for media not uploaded yet.

#### Scenario: Media is not uploaded in time
- **WHEN** the server answers 504 `M_NOT_YET_UPLOADED`
- **THEN** the SDK throws a response exception carrying that code
