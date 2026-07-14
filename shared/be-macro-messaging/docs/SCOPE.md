# be-macro-messaging - Module Scope

## Purpose
RabbitMQ messaging infrastructure — exchange/queue configuration, message publishing, event contracts, and consumer base classes.

## What This Module Does
- Configures RabbitMQ exchanges, queues, and bindings
- Provides `MessagePublisher` interface and `RabbitMessagePublisher` implementation
- Provides `BaseMessageConsumer` abstract class for consistent consumer behavior
- Provides dead-letter queue (DLQ) configuration
- Provides retry configuration for failed messages
- Defines shared event contracts: `DatasourceHistoryEvent`, `AnalysisCreatedEvent`
- Defines event enums: `HistoryEventType`, `HistoryStatus`
- Provides `QueueBuilder`, `QueueDefinition`, `QueueRegistrar` for dynamic queue management

## What This Module Does NOT Do
- Does NOT contain module-specific consumers (those live in each module)
- Does NOT contain business logic triggered by events
- Does NOT handle HTTP communication (that's `be-macro-integration-core`)

## Dependencies
- `spring-boot-starter-amqp`
- Jackson for JSON serialization

## Package Structure

```
com.bemacro.messaging/
├── config/
│   ├── ExchangeConfig.java
│   ├── JacksonConfig.java
│   ├── MessagingAutoConfiguration.java
│   ├── MessagingProperties.java
│   └── RabbitMQConfig.java
├── constant/
│   └── MessagingConstants.java
├── consumer/
│   └── BaseMessageConsumer.java
├── dlq/
│   └── DeadLetterConfig.java
├── event/
│   ├── DatasourceHistoryEvent.java
│   ├── HistoryEventType.java
│   ├── HistoryStatus.java
│   └── analysis/
│       └── AnalysisCreatedEvent.java
├── publisher/
│   ├── MessagePublisher.java
│   └── RabbitMessagePublisher.java
├── queue/
│   ├── QueueBuilder.java
│   ├── QueueDefinition.java
│   └── QueueRegistrar.java
└── retry/
    └── RetryConfig.java
```

## Rules
1. All inter-module async communication goes through RabbitMQ, not direct method calls
2. Event classes are shared contracts — changing them requires coordination with consumers
3. Consumers extend `BaseMessageConsumer` for consistent error handling and DLQ routing
