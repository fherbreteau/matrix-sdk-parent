# Spec Delta

## ADDED Requirements

### Requirement: JSON providers use shared model conversion semantics
All JSON providers MUST exhibit the same model-conversion behavior for SDK identifiers, explicit wire-name mappings, record components, and flattened/captured extra properties, while retaining provider-specific JSON tree parsing and scalar adapters. Reuse of a particular shared mapper implementation is not required.

#### Scenario: Identifier is serialized
- **WHEN** a model identifier such as `UserId` is serialized
- **THEN** every provider emits its wire string as a JSON scalar rather than an object

#### Scenario: Model has an exceptional wire name and extra properties
- **WHEN** a record component has an explicit wire-name exception and the record captures extra properties
- **THEN** providers map the declared key to the component and preserve only unmatched keys as extras

### Requirement: Parameterized JSON decoding supports the shared generic model contract
JSON providers MUST decode supported parameterized collections, maps, nested generic fields, and parameterized records using the complete requested type, and MUST reject invalid values rather than silently coercing them.

#### Scenario: Caller requests a nested parameterized record
- **WHEN** a caller requests a supported `TypeRef` containing nested collections or a parameterized record
- **THEN** the provider decodes the complete target type with its model mapping semantics

#### Scenario: Boxed Boolean target receives JSON null
- **WHEN** JSON null is supplied for a boxed `Boolean` target
- **THEN** decoding returns null

#### Scenario: Primitive Boolean target receives JSON null
- **WHEN** JSON null is supplied for a primitive `boolean` target
- **THEN** decoding fails explicitly

#### Scenario: Boolean target receives a string or number
- **WHEN** a JSON string or number is supplied for a Boolean target
- **THEN** decoding fails explicitly rather than converting the value to false

### Requirement: Closed enum decoding uses exact stable wire tokens consistently
All JSON providers MUST apply one shared exact-token rule for closed enums and MUST NOT accept alternate values through provider-specific case-insensitive fallbacks.

#### Scenario: Enum input differs only by case from its declared token
- **WHEN** a JSON enum value differs in case from every declared wire token
- **THEN** all providers reject it consistently under the codec error contract


### Requirement: Gson provider constructor is documented
The Gson provider MUST expose a documented public no-argument constructor for `ServiceLoader` use.

#### Scenario: Javadoc is generated for Gson provider
- **WHEN** module Javadocs are generated
- **THEN** the public provider constructor produces no default-constructor documentation warning
