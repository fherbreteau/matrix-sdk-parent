# Spec Delta

## ADDED Requirements

### Requirement: Paginated endpoints can be traversed lazily
For each paginated endpoint the SDK SHALL offer a stream of pages that sends the next request only when the next page is consumed, passing the token of the previous page, and ends when the server returns none.

#### Scenario: Application reads the first page only
- **WHEN** the stream is limited to one element
- **THEN** exactly one request is sent

#### Scenario: Pages are exhausted
- **WHEN** a page has no next token
- **THEN** the stream ends

#### Scenario: Server repeats a token
- **WHEN** a page returns the token used to request it
- **THEN** the stream ends instead of looping

#### Scenario: A page request fails
- **WHEN** the server answers with an error
- **THEN** consuming that element throws the same exception as the single-page method
