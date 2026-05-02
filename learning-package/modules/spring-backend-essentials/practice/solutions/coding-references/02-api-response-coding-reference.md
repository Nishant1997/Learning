# API Response Coding Reference

## Standard Response Envelopes
```java
import java.time.Instant;
import java.util.List;

public record ApiMeta(String requestId, Instant timestamp) {}

public record ApiResponse<T>(T data, ApiMeta meta) {}

public record ApiError(String code, String message, List<ErrorDetail> details, String requestId) {
    public static ApiError of(String code, String message, String requestId, List<ErrorDetail> details) {
        return new ApiError(code, message, details, requestId);
    }
}

public record ErrorDetail(String field, String reason) {}
```

## Controller Example
```java
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@Validated
class OrderController {

    @PostMapping
    ResponseEntity<ApiResponse<OrderResponse>> create(
            @RequestHeader("X-Request-Id") String requestId,
            @RequestBody @jakarta.validation.Valid CreateOrderRequest request) {

        OrderResponse response = new OrderResponse("order-123", "CREATED");
        ApiResponse<OrderResponse> body = new ApiResponse<>(response, new ApiMeta(requestId, java.time.Instant.now()));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}

record CreateOrderRequest(@jakarta.validation.constraints.NotBlank String customerId) {}
record OrderResponse(String orderId, String status) {}
```

## Centralized Error Mapping
```java
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiError> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("INVALID_INPUT", ex.getMessage(), "unknown", java.util.List.of()));
    }
}
```
