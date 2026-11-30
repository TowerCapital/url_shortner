# LinkVault URL Shortener Walkthrough

This walkthrough explains the implementation in the project, how to try it locally, and which large-scale system-design parts remain outside this single-machine demo.

## 1. Start the application

Open PowerShell in the `linkvault` project folder. With the Maven extraction path previously found on this machine:

```powershell
& "C:\tools\apache-maven\bin\mvn.cmd\apache-maven-3.10.2\bin\mvn.cmd" spring-boot:run
```

The default configuration stores URLs in `data/urls.json`. Open:

- Dashboard: <http://localhost:8080/>
- Admin integrations: <http://localhost:8080/admin>
- Link manager: <http://localhost:8080/links>

The Admin page reports the selected URL store and Redis connectivity. Kafka and in-memory storage are shown as inactive.

## 2. Create and resolve a short link

The app retains the existing browser form, custom aliases, editing, and deletion. When no alias is supplied, generated codes use seven Base62 characters from:

```text
0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ
```

For example, the first generated numeric ID encodes as `0000001`. Seven Base62 characters provide `62^7` possible IDs. Re-submitting the same normalized destination without a custom alias reuses its existing generated link.

The new versioned API accepts `longUrl`:

```powershell
Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/v1/data/shorten" `
  -ContentType "application/json" `
  -Body '{"longUrl":"https://example.com"}'
```

It returns a JSON object such as:

```json
{
  "shortUrl": "http://localhost:8080/0000001"
}
```

Open the returned URL in a browser. The app looks up the destination, records the click, and responds with **HTTP 302**. The versioned redirect form is also available at `/api/v1/{shortCode}`. The existing `/api/urls` and `/{shortCode}` routes remain available to avoid breaking the current UI.

## 3. Understand ID generation and persistence

Each record keeps its existing UUID for the current edit/delete API and also records a numeric ID used for generated codes.

- In JSON mode, `FileUrlRepository` increments a sidecar file named `data/urls.json.sequence`. Both files are local to the application and are not safe for multiple app instances writing concurrently.
- In Redis storage mode, `RedisUrlRepository` gets IDs with Redis `INCR`, which allocates IDs atomically on that Redis server.
- Custom aliases remain supported. They are checked for duplicates and still receive a numeric record ID.
- Existing `urls.json` records remain readable. Switching to Redis does not copy JSON data into Redis.

The URL repository remains behind the `UrlRepository` interface, so link-management and redirect services use the same contract for either store.

## 4. Enable Redis storage or the lookup cache

Redis is optional. Start a Redis server on `localhost:6379` before selecting either Redis feature.

To make Redis the URL store:

```powershell
& "C:\tools\apache-maven\bin\mvn.cmd\apache-maven-3.10.2\bin\mvn.cmd" spring-boot:run "-Dspring-boot.run.arguments=--linkvault.storage=redis"
```

To keep JSON as the source of truth and enable Redis as a five-minute redirect lookup cache:

```powershell
& "C:\tools\apache-maven\bin\mvn.cmd\apache-maven-3.10.2\bin\mvn.cmd" spring-boot:run "-Dspring-boot.run.arguments=--linkvault.cache.enabled=true"
```

The cache lifetime is configurable with `linkvault.cache.ttl-seconds`; Redis host and port use Spring Boot's `spring.data.redis.host` and `spring.data.redis.port` properties. Cache connection or serialization errors are surfaced to the caller rather than silently treated as misses.

## 5. Request protection and click analytics

URL creation is limited to 60 requests per client IP per minute by default. Change `linkvault.rate-limit.creates-per-minute` to set another positive limit. Exceeding it returns HTTP 429.

Click totals and click timestamps continue to be recorded for each redirect. The 302 response is intentional: unlike a permanently cached redirect, it sends repeat visits back through LinkVault so the app can count them.

## 6. Run the tests

From the project directory:

```powershell
& "C:\tools\apache-maven\bin\mvn.cmd\apache-maven-3.10.2\bin\mvn.cmd" test
```

Tests cover Base62 boundaries, ID persistence, idempotent URL creation, Redis repository/cache behavior, rate limiting, Admin rendering, and the versioned create-and-redirect flow.

## 7. Scale and reliability boundaries

This implementation demonstrates the core URL-shortener flows; it does not provision infrastructure or promise production capacity for 100 million new URLs per day.

- JSON mode is a single-process demo store.
- Redis mode uses a Redis ID counter and record keys, but some lookups scan the record index.
- The Redis lookup cache stores URL records; multi-instance click updates need atomic shared counters or a durable event pipeline to avoid stale-count races.
- The rate limiter is process-local, not coordinated across a cluster.
- PostgreSQL, database sharding/replication, a load balancer, a distributed rate limiter, and multi-region failover are not configured.
- The project does not automatically migrate existing JSON data when Redis is selected.

Those are deployment and data-model steps for a production system, not guarantees supplied by this local project.
