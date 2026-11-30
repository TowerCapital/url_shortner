# LinkVault — Custom URL Shortener

A small Spring Boot + Thymeleaf URL shortener with custom aliases, redirect tracking, a dashboard, and configurable JSON-file or Redis persistence. Kafka is not configured.

## Features

- Generate a fixed-width, seven-character Base62 code automatically or choose a custom alias.
- Return the existing code when the same normalized destination is shortened again without a custom alias.
- Redirect `http://localhost:8080/{alias}` to the saved destination.
- Track total clicks and a seven-day click activity chart.
- View, search, edit, copy, and delete shortened links.
- Store records in `data/urls.json` using Jackson and Java file I/O.
- Optionally store URL records in Redis or enable Redis as a TTL-based redirect lookup cache; JSON-file storage remains the default.
- Rate-limit URL creation to 60 requests per client IP per minute by default.
- View Redis, Kafka, in-memory, and local JSON integration status in the Admin page.
- Responsive dashboard UI; no frontend framework or chart library required.

## Requirements

- JDK 17 or newer
- Apache Maven 3.6.3 or newer
- A modern browser

## Run locally

1. Extract the ZIP.
2. Open a terminal in the extracted `linkvault` folder.
3. Run:

   ```bash
   mvn spring-boot:run
   ```

4. Open **http://localhost:8080**.

To build an executable JAR:

```bash
mvn clean package
java -jar target/linkvault-1.0.0.jar
```

The application creates `data/urls.json` automatically if it does not exist. The default data path is relative to the folder from which the application is started. To use another path, set:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--linkvault.data-file=./my-data/urls.json"
```

### Optional Redis storage and cache

The default storage remains the local JSON file. To use Redis for URL storage, start a Redis server and launch LinkVault with `linkvault.storage=redis`:

```powershell
& "C:\path\to\mvn.cmd" spring-boot:run "-Dspring-boot.run.arguments=--linkvault.storage=redis"
```

Spring Boot's `spring.data.redis.host` and `spring.data.redis.port` settings configure the Redis connection (defaults: `localhost:6379`). The Admin page shows whether Redis is selected and reachable. Kafka and in-memory storage are shown as deactivated. Switching to Redis does not automatically migrate existing records from `data/urls.json`.

To leave JSON as the source of truth and enable a Redis redirect lookup cache instead, use `--linkvault.cache.enabled=true`. The cache expires after five minutes by default; change `linkvault.cache.ttl-seconds` to adjust the TTL. Either Redis option requires a running Redis server. Cache failures are surfaced rather than silently treated as cache misses.

## Project structure

```text
linkvault/
├── data/urls.json
├── src/main/java/com/linkvault/
│   ├── config/          Jackson date configuration
│   ├── controller/      MVC pages, versioned REST API, redirects
│   ├── dto/              Request objects and validation
│   ├── exception/        Custom exceptions
│   ├── model/            URL record model
│   ├── repository/       Repository interface, JSON file, Redis
│   └── service/          Base62, URL, cache, rate-limit, analytics logic
└── src/main/resources/
    ├── static/css/       Dashboard styling
    ├── static/js/        Browser interactions and chart
    └── templates/        Thymeleaf pages
```

See [WALKTHROUGH.md](./WALKTHROUGH.md) for a step-by-step explanation, API examples, Redis options, and scale limitations.

## API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/urls` | List saved links |
| `POST` | `/api/urls` | Create a link |
| `PUT` | `/api/urls/{id}` | Update destination |
| `DELETE` | `/api/urls/{id}` | Delete a link |
| `GET` | `/api/analytics` | Dashboard analytics |
| `GET` | `/{shortCode}` | Track click and redirect |
| `POST` | `/api/v1/data/shorten` | Create or reuse a short link from `{ "longUrl": "..." }` |
| `GET` | `/api/v1/{shortCode}` | Track click and issue a 302 redirect |

Example create request:

```json
{
  "originalUrl": "https://github.com",
  "customAlias": "github"
}
```

Set `customAlias` to an empty string to generate a seven-character Base62 code. Aliases must be 3–30 characters and may contain letters, numbers, hyphens, or underscores. The versioned endpoint accepts `longUrl` and returns a JSON object with `shortUrl`.

## How file persistence works

`UrlRepository` defines the storage contract. `FileUrlRepository` implements it using Jackson to read and write `data/urls.json`. Writes are synchronized within the running application and use a temporary file followed by an atomic replacement where the file system supports it. This avoids partially-written JSON if the process is interrupted during a normal save.

Generated links use a monotonically increasing numeric ID encoded with the Base62 alphabet `0-9`, `a-z`, `A-Z`. Seven characters represent up to 62^7 IDs. File mode persists its next ID in `data/urls.json.sequence`; Redis mode allocates IDs with Redis `INCR`. Existing JSON records remain readable and are not rewritten until they are next updated.

This is intentionally a learning/demo implementation, not a production deployment for 100 million new URLs per day. File mode is single-instance and has no cross-process locking. Redis mode uses a Redis set for record IDs and scans records for some lookups; it is not a sharded relational database. The optional lookup cache stores click counts and history with the cached record and is safest for one application instance; multi-instance analytics need atomic shared counters or an event pipeline. The creation rate limiter is also per application instance. Back up `data/urls.json` before manually editing it.

## Syllabus concepts demonstrated

| Java / OOP topic | Where to explain it |
|---|---|
| Classes and objects | `UrlRecord`, services, controllers, repository |
| Constructors | `UrlRecord` constructors and Spring dependency injection |
| Encapsulation | Private model fields with getters/setters |
| Method overriding | `@Override` repository methods |
| Interfaces and polymorphism | `UrlRepository` and `FileUrlRepository` |
| Packages and access control | Layered `com.linkvault.*` packages |
| Collections | `List`, `ArrayList`, streams, `Map` |
| Exception handling | Custom exceptions and REST exception handlers |
| File handling | `Files`, `Path`, `readValue`, `writeValue`, temp-file replacement |
| Java time API | `LocalDateTime` click timestamps and daily analytics |

Not every syllabus bullet is forced into the application. For example, Java has no deterministic destructor; `finalize()` is deprecated and deliberately not used. Inheritance is also not added artificially where composition and interfaces are clearer.

## Notes

- The UI uses Google Fonts when an internet connection is available; system font fallbacks are included.
- By default, application data is local to the machine running Spring Boot. Redis modes use the configured Redis service. A short link is reachable by other devices only if they can reach the app and its port.
- For a classroom demo, run the app and create a few links, then open them in a new tab to populate click analytics.
