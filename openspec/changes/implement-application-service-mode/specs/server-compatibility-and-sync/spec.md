# Spec Delta

## ADDED Requirements

### Requirement: Application-service sync requires a virtual user identity
An application-service `/sync` request MUST include a virtual user's `user_id`; the sender-localpart identity alone is insufficient.

#### Scenario: Virtual-user client performs sync
- **WHEN** an application-service client with a `user_id` performs `/sync`
- **THEN** the request includes that virtual-user identity

#### Scenario: Sender client performs sync
- **WHEN** an application-service sender client without a virtual `user_id` attempts `/sync`
- **THEN** the SDK rejects the operation before sending a request
