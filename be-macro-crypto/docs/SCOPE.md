# be-macro-crypto - Module Scope

## Purpose
Encryption/decryption services for sensitive data at rest (tokens, credentials).
Provides transparent JPA attribute encryption via `@Convert`.

## What This Module Does
- Provides `CryptoService` for AES encryption/decryption
- Provides `EncryptedStringConverter` JPA AttributeConverter for transparent column encryption
- Provides auto-configuration (`CryptoAutoConfiguration`) and properties (`CryptoProperties`)
- Provides `CryptoServiceHolder` for static access in JPA converters

## What This Module Does NOT Do
- Does NOT handle authentication or authorization
- Does NOT manage user sessions or JWT tokens
- Does NOT contain business logic

## Dependencies
- `spring-boot-starter`
- No internal module dependencies

## Package Structure

```
com.bemacro.crypto/
├── config/
│   ├── CryptoAutoConfiguration.java
│   ├── CryptoProperties.java
│   └── CryptoServiceHolder.java
├── converter/
│   └── EncryptedStringConverter.java
└── service/
    └── CryptoService.java
```

## Rules
1. All sensitive fields (tokens, API keys, passwords) must use `@Convert(converter = EncryptedStringConverter.class)`
2. Encryption key is configured via application properties, never hardcoded
