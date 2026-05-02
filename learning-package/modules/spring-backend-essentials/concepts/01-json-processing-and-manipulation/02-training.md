# JSON Processing and Manipulation - Training

## Training Objective
Learn JSON parsing, transformation, and validation from beginner to production-ready level.

## Stage 1: Fundamentals
### Exercise A
- Parse a user JSON string into `UserDto`.
- Serialize `UserDto` back to JSON.

Expected methods:
- `readValue`
- `writeValueAsString`

### Exercise B
- Parse `List<OrderDto>` using `TypeReference<List<OrderDto>>`.

Expected method:
- `readValue` with `TypeReference`

## Stage 2: Compatibility
### Exercise C
- Add a new field `role` to DTO.
- Ensure old payloads still parse.

Expected methods/annotations:
- `@JsonAlias`
- `@JsonIgnoreProperties(ignoreUnknown = true)`

### Exercise D
- Parse unknown fields without failure, but log them.

Expected methods:
- `configure(FAIL_ON_UNKNOWN_PROPERTIES, false)`
- custom validator/logging hook

## Stage 3: Data Quality
### Exercise E
- Validate money fields as `BigDecimal` and non-negative.
- Validate required fields using Bean Validation.

Expected tools:
- `@NotNull`, `@PositiveOrZero`
- `ObjectMapper` + validation step

### Exercise F
- Standardize date serialization to ISO-8601 timezone-aware format.

Expected setup:
- `JavaTimeModule`
- `WRITE_DATES_AS_TIMESTAMPS` disabled

## Self-Check
- Can you parse nested generic payloads?
- Can you safely handle unknown/new fields?
- Can you explain when to use tree model vs DTO?
- Can you prevent precision loss and timezone bugs?
