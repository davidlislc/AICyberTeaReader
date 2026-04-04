# AICyberTeaReader

An LLM agent project that compiles Cyber Security Reports from ML/DL analysis results. It consumes events from Kafka (produced by the AICyberSanitizer), uses Spring AI (OpenAI) to generate report content, and persists results to a MySQL database managed by AICyberGroup.

---

## Prerequisites

Before running AICyberTeaReader, you must have the following two projects **up and running**:

| Project | Repository | Provides |
|---|---|---|
| **AICyberSanitizer** | https://github.com/davidlislc/sanitizer-engine | Kafka infrastructure (broker + topics) consumed by TeaReader |
| **AICyberGroup** | https://github.com/davidlislc/AiCyberGroup | MySQL server used by TeaReader for persistence |

Start those projects first, then proceed with the steps below.

---

## Tech Stack

- Java 21
- Spring Boot 3.3.0
- Spring Data JPA
- Spring Kafka
- Spring AI 1.0.0 (OpenAI)
- MySQL
- Lombok

---

## Build

```bash
./mvnw clean package
```

## Run

```bash
./mvnw spring-boot:run
```

### Running with a Spring Profile

The application ships with two profiles — `dev` (default) and `prod`.  
Pass the desired profile via the `-Dspring-boot.run.profiles` flag:

**Development profile** (verbose SQL logging, `gpt-4o-mini`, env-var defaults for local use):
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

**Production profile** (connection pooling, strict env-vars required, `gpt-4o`):
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

Alternatively, set the `SPRING_PROFILES_ACTIVE` environment variable instead:
```bash
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

| Profile | `ddl-auto` | OpenAI model | Log level |
|---------|-----------|--------------|-----------|
| `dev`   | `update`  | `gpt-4o-mini` | DEBUG    |
| `prod`  | `validate`| `gpt-4o`      | WARN     |

> **Note:** The `prod` profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, and `OPENAI_API_KEY` to be set as environment variables — no defaults are provided.

## Test

```bash
./mvnw test
```
