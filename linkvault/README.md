# LinkVault — Custom URL Shortener

A small Spring Boot + Thymeleaf URL shortener with custom aliases, redirect tracking, a dashboard, and configurable JSON-file or Redis persistence. Kafka is not configured.

## Features

- Generate a short code automatically or choose a custom alias.
- Redirect `http://localhost:8080/{alias}` to the saved destination.
- Track total clicks and a seven-day click activity chart.
- View, search, edit, copy, and delete shortened links.
- Store records in `data/urls.json` using Jackson and Java file I/O.
- Optionally store URL records in Redis; JSON-file storage remains the default.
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

### Optional Redis storage

The default storage remains the local JSON file. To use Redis, start a Redis server and launch LinkVault with `linkvault.storage=redis`:

```powershell
& "C:\path\to\mvn.cmd" spring-boot:run "-Dspring-boot.run.arguments=--linkvault.storage=redis"
```

Spring Boot's `spring.data.redis.host` and `spring.data.redis.port` settings configure the Redis connection (defaults: `localhost:6379`). The Admin page shows whether Redis is selected and reachable. Kafka and in-memory storage are shown as deactivated. Switching to Redis does not automatically migrate existing records from `data/urls.json`.

## Project structure

```text
linkvault/
├── data/urls.json
├── src/main/java/com/linkvault/
│   ├── config/          Jackson date configuration
│   ├── controller/      MVC pages, REST API, short-link redirects
│   ├── dto/              Request objects and validation
│   ├── exception/        Custom exceptions
│   ├── model/            URL record model
│   ├── repository/       Repository interface + JSON file implementation
│   └── service/          URL and analytics business logic
└── src/main/resources/
    ├── static/css/       Dashboard styling
    ├── static/js/        Browser interactions and chart
    └── templates/        Thymeleaf pages
```

## API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/urls` | List saved links |
| `POST` | `/api/urls` | Create a link |
| `PUT` | `/api/urls/{id}` | Update destination |
| `DELETE` | `/api/urls/{id}` | Delete a link |
| `GET` | `/api/analytics` | Dashboard analytics |
| `GET` | `/{shortCode}` | Track click and redirect |

Example create request:

```json
{
  "originalUrl": "https://github.com",
  "customAlias": "github"
}
```

Set `customAlias` to an empty string to generate a random seven-character code. Aliases must be 3–30 characters and may contain letters, numbers, hyphens, or underscores.

## How file persistence works

`UrlRepository` defines the storage contract. `FileUrlRepository` implements it using Jackson to read and write `data/urls.json`. Writes are synchronized within the running application and use a temporary file followed by an atomic replacement where the file system supports it. This avoids partially-written JSON if the process is interrupted during a normal save.

This is intentionally a learning/demo storage layer, not a production database. It is designed for a single application instance and a small dataset. It does not provide cross-process locking, database transactions, backups, or high-concurrency guarantees. Back up `data/urls.json` before manually editing it.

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
- All application data is local to the machine running Spring Boot. A short link is reachable by other devices only if they can reach that machine and its port.
- For a classroom demo, run the app and create a few links, then open them in a new tab to populate click analytics.
