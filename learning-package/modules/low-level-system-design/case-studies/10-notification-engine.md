# Notification Engine LLD

Focus:
- Channel abstraction (email, SMS, push)
- Template rendering
- Retry and deduplication

Key objects:
- Notification, ChannelHandler, TemplateService, DeliveryAttempt, RetryPolicy

Core tradeoff:
- Channel-specific customization vs unified generic pipeline.