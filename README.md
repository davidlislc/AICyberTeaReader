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

## Test

```bash
./mvnw test
```
