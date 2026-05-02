# Creational Patterns

## 1. What It Is and Why It Matters

Creational patterns control object creation to improve flexibility, lifecycle control, and readability.

Core patterns:
- Factory Method
- Abstract Factory
- Builder
- Prototype
- Singleton (use sparingly)

## 2. How It Works

Use cases:
- Factory: hide construction details behind interface.
- Builder: create complex immutable objects safely.
- Abstract Factory: families of related objects.

## 3. Common Approaches

- In Spring, dependency injection often replaces manual factories.
- Builders are ideal for objects with optional fields.
- Singleton is mostly infrastructure-scoped via container lifecycle.

## 4. Build From Scratch (Java Sketch)

```java
public interface ReportExporter {
    byte[] export(ReportData data);
}

public final class PdfReportExporter implements ReportExporter { }
public final class CsvReportExporter implements ReportExporter { }

public final class ReportExporterFactory {
    public static ReportExporter from(String format) {
        return switch (format) {
            case "pdf" -> new PdfReportExporter();
            case "csv" -> new CsvReportExporter();
            default -> throw new IllegalArgumentException("Unsupported format");
        };
    }
}
```

## 5. Edge Cases and Failure Modes

- Overusing abstract factories in simple flows.
- Builders that skip required field validation.
- Singleton with hidden mutable state causing test flakiness.

## 6. Interview Tradeoff Q and A

Q: Builder vs telescoping constructor?
A: Builder improves readability and optional-parameter safety at cost of more code.

## 7. When Not To Use

- Avoid pattern usage by default when plain constructor is clear and sufficient.
