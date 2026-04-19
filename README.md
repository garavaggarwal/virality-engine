# Virality Engine Guardrails Application

A robust, high-performance Spring Boot 3 microservice acting as a central API gateway and guardrail system.
This project uses Java 17+, PostgreSQL, and Redis to test strict stateless guardrails, concurrency handling, and batch-scheduling.

## Setup Instructions

1. Start underlying dependencies (PostgreSQL + Redis):
   ```bash
   docker-compose up -d
   ```
2. Build and run the Spring Boot application (using Maven wrapper):
   ```bash
   ./mvnw spring-boot:run
   ```
   *(Note: The `users` and `bots` tables need a few mock records explicitly created or handled differently, assuming Spring JPA will `update` DDL upon start).*

## The Concurrency Solution (Phase 2)

**Requirement:** Ensure thread safety when exactly 200 bots hit the endpoint concurrently. The `Horizontal Cap` must perfectly stop at 100 comments. Database state is gate-kept by Redis context.

**Thread-Safe Guarantee (`Lua Scripts`):**
Instead of relying on Java-level synchronization or purely fetching `GET` then sending `INCR` to Redis, this solution utilizes **Redis Lua Scripts**. 
- Because Redis is single-threaded, a Lua script evaluates atomically. 
- The script in `src/main/resources/scripts/guardrail.lua` acts as a distributed lock and counter enforcer simultaneously. It evaluates depth level, retrieves the cooldown tracker, checks the bot counter cap, and increments the database, all in one un-interruptible execution phase. 
- By completing all capability checks natively inside Redis, it guarantees ZERO race conditions without placing memory or lock overhead onto the stateless Spring Boot nodes. 

## Core Architecture Design
- **Entities:** Extends `User` and `Bot` gracefully utilizing JPA's `@Inheritance(strategy = InheritanceType.JOINED)` alongside `Actor`.
- **Batching Notifications:** Instead of aggressively hitting users with alerts upon Bot replies, updates are enqueued securely into a `Redis List` with a cooldown lock limit. A globally scheduled `@Scheduled` cron sweeps the lists every 5 minutes and pushes a single consolidated message per user.

## Delivered Artifacts
- **Postman Collection**: Refer to `virality-engine-postman.json` at the root of the project to test the endpoints locally.
- **Docker Compose**: Included `docker-compose.yml` mounts standard PG15 and Redis configurations.
- **Unit/Integration Tests**: `EngineApplicationTests.java` embodies the "Spam Test" showcasing 200 concurrent bot bursts to prove absolute race condition protection against the capping thresholds.
