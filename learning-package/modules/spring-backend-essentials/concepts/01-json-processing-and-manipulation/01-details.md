# JSON Processing and Manipulation - Details

## What You Must Know First
In Spring backends, JSON is a contract, not just a format. A small serialization change can break mobile apps, partner integrations, and event consumers.

## Primary Library
- Jackson (`com.fasterxml.jackson`)

## Maven Coordinates (Typical)
```xml
<dependency>
  <groupId>com.fasterxml.jackson.core</groupId>
  <artifactId>jackson-databind</artifactId>
</dependency>
<dependency>
  <groupId>com.fasterxml.jackson.datatype</groupId>
  <artifactId>jackson-datatype-jsr310</artifactId>
</dependency>
```

## Must-Know Classes and Methods

### ObjectMapper
- `readValue(String, Class<T>)`: JSON string -> object
- `readValue(String, TypeReference<T>)`: JSON -> generic type
- `writeValueAsString(Object)`: object -> JSON string
- `convertValue(Object, Class<T>)`: object mapping without JSON text roundtrip
- `treeToValue(JsonNode, Class<T>)`: tree -> object
- `valueToTree(Object)`: object -> tree
- `readerForUpdating(Object)`: partial update/merge onto existing object

### JsonNode Tree Model
- `path(String)`: safe access (no exception)
- `get(String)`: direct access (can return null)
- `asText()`, `asInt()`, `asBoolean()`: typed extraction
- `isMissingNode()`: check for absent path

### Configuration Methods
- `configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)`
- `setSerializationInclusion(JsonInclude.Include.NON_NULL)`
- `registerModule(new JavaTimeModule())`
- `disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)`

## Important Annotations
- `@JsonProperty("field_name")`: bind custom JSON name
- `@JsonIgnore`: skip field in JSON
- `@JsonInclude(Include.NON_NULL)`: skip nulls
- `@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ssXXX")`: date format
- `@JsonAlias({"legacyName"})`: support old field names
- `@JsonIgnoreProperties(ignoreUnknown = true)`: tolerant reader for DTO

## When to Use Which Approach
1. Typed DTO binding: stable contracts
2. JsonNode tree: dynamic payloads or partial unknown structures
3. Streaming (`JsonParser`): very large payloads / low memory pipelines

## Common Failure Modes
1. Floating-point money (`double`) instead of `BigDecimal`
2. Timezone ambiguity (`LocalDateTime` without zone)
3. Breaking field rename without alias/version strategy
4. Using entity models directly as API contracts

## Golden Rules
- Keep external DTOs separate from internal entities.
- Prefer additive changes to response contracts.
- Always test unknown fields, nulls, and new enum values.
