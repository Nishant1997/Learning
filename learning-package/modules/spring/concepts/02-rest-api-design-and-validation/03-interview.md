# REST API Design and Validation — Interview Questions

Questions are ordered by seniority level. Expected answer depth increases significantly at each level.

---

## Level 1: Junior (0–2 years)
*Tests: basic annotation knowledge, HTTP mechanics, controller structure.*

**Q1. What is the difference between `@RestController` and `@Controller`?**
> `@RestController` is a shorthand for `@Controller` + `@ResponseBody` on every method. Every return value is serialised directly to the HTTP response body. Use `@Controller` when you need to render views (Thymeleaf, JSP). Use `@RestController` for JSON APIs.

**Q2. What does `@RequestBody` do and how does Spring deserialise it?**
> `@RequestBody` maps the HTTP request body to a method parameter. Spring uses the registered `HttpMessageConverter` (Jackson by default) to deserialise JSON into the target type. If the content type does not match or JSON is malformed, Spring returns 400 Bad Request.

**Q3. How do you return a 201 Created status from a controller?**
> Return a `ResponseEntity` with `ResponseEntity.status(HttpStatus.CREATED).body(payload)`, or annotate the method with `@ResponseStatus(HttpStatus.CREATED)`.

**Q4. What is `@Valid` and where do you place it?**
> `@Valid` triggers Bean Validation on the annotated parameter. Place it on the `@RequestBody` parameter in the controller method. Spring throws `MethodArgumentNotValidException` if any constraint fails, which you can handle centrally.

**Q5. What is the difference between `@PathVariable` and `@RequestParam`?**
> `@PathVariable` extracts a value from the URI path (e.g. `/orders/{id}`). `@RequestParam` extracts a query string parameter (e.g. `/orders?page=2`). Both can be made optional with `required = false`.

---

## Level 2: Mid-Level (2–5 years)
*Tests: DTO design, error handling, validation depth, contract discipline.*

**Q1. Why should you not expose JPA entity objects directly from REST controllers?**
> Entities couple the API shape to the database schema. Adding a column changes the API response. Bidirectional relationships cause infinite recursion during serialisation. Lazy-loaded collections throw `LazyInitializationException` outside a transaction. Always map to DTOs/records — you control what the contract exposes.

**Q2. How do you implement centralised error handling in Spring?**
> `@RestControllerAdvice` is a class-level annotation that makes a class a cross-cutting exception handler for all controllers. Methods annotated with `@ExceptionHandler(SomeException.class)` intercept that exception and return a structured response. Centralising here means one consistent error envelope shape everywhere.

**Q3. How do you validate nested objects in a DTO and return field-level errors?**
> Annotate nested object fields with `@Valid` in the parent DTO. Add Bean Validation constraints inside the nested class. In the `@ExceptionHandler`, extract `BindingResult.getFieldErrors()` and map each to `field → message`, returning them in the response `fieldErrors` map.

**Q4. What is `@JsonInclude(NON_NULL)` and when do you use it?**
> It tells Jackson to omit null fields from the serialised JSON. Use it on response DTOs to avoid sending `"field": null` to clients — reduces payload size and avoids clients deriving meaning from nulls vs absent fields.

**Q5. How do you document and test your API contract?**
> SpringDoc OpenAPI auto-generates an OpenAPI 3 spec from your controller annotations. Add `@Operation` and `@Schema` for richer documentation. Write `@WebMvcTest` contract tests that assert the response shape — this catches breaking changes before they reach clients.

---

## Level 3: Senior (5–8 years)
*Tests: API evolution strategy, versioning, performance at the controller layer.*

**Q1. You need to rename a response field without breaking existing clients. What is your strategy?**
> Additive change only in the same version: add the new field alongside the old one. Annotate the old field with `@Deprecated` and a deprecation notice. Give clients a migration window (e.g. 2 releases). Remove the old field only after confirming zero usage via access logs or client-version headers. Contract tests enforce both shapes across the window.

**Q2. Your service has v1 used by many clients for 2 years. You have breaking changes in v2. How do you manage this?**
> Version via URL prefix (`/v1/orders`, `/v2/orders`) — explicit and LB-friendly. Keep v1 and v2 controllers sharing the same service layer, mapping to different DTOs. Set a sunset header on v1 responses. Track client versions from the `User-Agent` or a custom header. Define a hard sunset date and enforce it.

**Q3. How does Spring MVC dispatch a request from TCP socket to your controller method?**
> The Servlet container receives bytes, wraps them in `HttpServletRequest`, and hands off to `DispatcherServlet`. `DispatcherServlet` queries `HandlerMapping` to find the matching controller method. `HandlerAdapter` resolves method parameters via `HandlerMethodArgumentResolver` (`@RequestBody` triggers Jackson). The return value is processed by `HandlerMethodReturnValueHandler` (`@ResponseBody` triggers Jackson serialisation). `HttpMessageConverter` writes the response body.

**Q4. Your controller has large downstream calls and you are hitting thread exhaustion at high load. What do you change?**
> Migrate to WebFlux with reactive `Mono`/`Flux` return types to use non-blocking I/O. If staying on MVC, switch to a dedicated virtual-thread pool. Spring Boot 3.2+ supports virtual threads natively via `spring.threads.virtual.enabled=true`.

---

## Level 4: Staff / Principal (8+ years)
*Tests: API governance, versioning at scale, design tradeoffs.*

**Q1. Your API has 12 clients and you need a v3 with breaking changes. Design the full migration strategy.**
> Phase 1: Inventory all clients and their v1/v2 usage via logs. Phase 2: Release v3 alongside v1/v2 — no clients are broken. Phase 3: Build a migration guide per client. Phase 4: Set a deprecation header on v1/v2 with a sunset date 6 months out. Phase 5: After each client migrates, confirm via usage metrics. Phase 6: Remove v1/v2 only after zero usage is confirmed. Run contract tests for all 3 versions throughout.

**Q2. A developer returns `List<Map<String, Object>>` from a controller. What is wrong and what do you enforce?**
> It is an untyped contract — callers must read implementation to understand keys; any internal refactor silently breaks clients; there are no validation constraints. Replace with a typed response record. Enforce via ArchUnit rule: no controller return type may be a raw Map or raw Collection.

---

## Level 5: Distinguished Engineer
*Tests: REST vs alternatives, first-principles API design.*

**Q1. REST, GraphQL, gRPC — when does each design approach win?**
> REST wins for public-facing APIs — ubiquitous tooling, HTTP caching, human-readable. GraphQL wins when clients with very different data requirements drive over-fetch/under-fetch complaints — single endpoint, client-controlled shape. gRPC wins for internal high-throughput service-to-service calls — binary wire format (Protobuf), strongly-typed IDL enforced at compile time, bidirectional streaming, 5–10x more efficient than JSON/HTTP. Avoid REST internally when latency <10ms is required, you need streaming contracts, or schema evolution speed is critical.
