# loblaws

Loblaws coding exercise: a Spring Boot REST service that returns an author's article history,
built from the HackerRank mock APIs (`article_users` and `articles`). There is no database; all
data is fetched from those APIs at request time.

## Development session video

Complete, unedited recording of the development session (with audio):
https://drive.google.com/file/d/1uN5G17tOGo5I7oFRSlXpdPPnJwYSe9k2/view?usp=drive_link

## Quick start

Pick **one** of the two options below. Both start the service on http://localhost:8080.

Get the code first (or download the ZIP from GitHub and unzip it):

```bash
git clone https://github.com/melletta/loblaws.git
cd loblaws
```

### Option A: Docker (no Java needed)

Requires [Docker Desktop](https://www.docker.com/products/docker-desktop/) (or Docker Engine) to be
running. The same commands work on macOS, Linux and Windows.

```bash
docker build -t loblaws-author-history .
docker run --rm -p 8080:8080 loblaws-author-history
```

The first build takes a few minutes while it downloads Java, Maven and the dependencies. To use a
different port on your machine, change the first number, e.g. `-p 8081:8080`.

### Option B: Java 21

Requires **Java 21** (a JDK, e.g. [Eclipse Temurin 21](https://adoptium.net/temurin/releases/?version=21)).
Check it first; the output must show version 21:

```bash
java -version
```

Maven does **not** need to be installed: the project includes the Maven wrapper, which downloads
Maven itself on first use. The wrapper uses `JAVA_HOME` if it is set, otherwise `java` on your
`PATH`, so make sure whichever it is points to Java 21.

**1. Build** (compiles, runs the tests and creates the jar):

| Terminal | Command |
|----------|---------|
| macOS / Linux | `./mvnw clean package` |
| Windows PowerShell | `.\mvnw.cmd clean package` |
| Windows Command Prompt | `mvnw.cmd clean package` |

The first build takes a minute or two while Maven and the dependencies download. It should end
with `BUILD SUCCESS`. Two log lines reading `ERROR ... Backend API call failed` appear during the
tests: they are expected, logged by the tests that check error handling.

**2. Run** (the same command in every terminal):

```bash
java -jar target/assessment-0.0.1-SNAPSHOT.jar
```

To use a different port: `java -jar target/assessment-0.0.1-SNAPSHOT.jar --server.port=8081`

### Is it running?

Wait for a log line like `Started AssessmentApplication in 2.5 seconds`, then open
http://localhost:8080/api/authorHistory?author=epaga in a browser, or:

```bash
curl "http://localhost:8080/api/authorHistory?author=epaga"
```

Press **Ctrl+C** in the terminal to stop it.

### Troubleshooting

- **`Port 8080 was already in use`**: another program is using the port. Use another port as shown
  above (`-p 8081:8080` for Docker, `--server.port=8081` for Java) and change the URL to match.
- **`mvnw.cmd` is not recognized** in PowerShell: prefix it with `.\` as in the table above.
- **`release version 21 not supported`** or similar compile errors: the wrapper is using an older
  Java. Point `JAVA_HOME` at Java 21, or use Option A.
- **`./mvnw: Permission denied`** on macOS / Linux: run `chmod +x mvnw` once.
- **502 Bad Gateway** responses: the service cannot reach https://jsonmock.hackerrank.com; check
  your internet connection.

### Running without the jar (development)

`./mvnw spring-boot:run` (PowerShell: `.\mvnw.cmd spring-boot:run`) builds and starts the app in
one step. To change the port this way, quote the argument in PowerShell:
`.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"`.

## Usage

```
GET /api/authorHistory?author=<username>[&page=<n>]
```

| Parameter | Required | Description |
|-----------|----------|-------------|
| `author`  | yes      | Author username; surrounding spaces are trimmed. Returns 400 if missing or blank |
| `page`    | no       | Page of articles to start from (default 1); every page after it up to `total_pages` is fetched as well. Returns 400 if below 1 |

Example:

```bash
curl "http://localhost:8080/api/authorHistory?author=epaga"
```

```json
["A Message to Our Customers","“Was isolated from 1999 to 2006 with a 486. Built my own late 80s OS”","Apple’s declining software quality"]
```

## Business rules implemented

1. Query `article_users?username=<author>` and read the `about` field (see limitations).
2. Query `articles?author=<author>` and, for each record, add `title` to the history;
   if `title` is null or blank use `story_title`; if both are null or blank skip the record.
   "Blank" means empty after trimming whitespace, so a title of only spaces is never returned.
3. Repeat step 2 for every page up to `total_pages`.
4. Return the history as a string array.

## Error handling

Errors are returned as [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details
(`application/problem+json`):

| Situation | Status |
|-----------|--------|
| `author` missing or blank, or `page` below 1 | 400 Bad Request |
| Backend returns an error status, is unreachable, or sends an unreadable body | 502 Bad Gateway |
| Backend does not respond within the configured timeout | 504 Gateway Timeout |

```json
{"detail":"The article backend is unavailable or returned an invalid response.","status":502,"title":"Bad Gateway"}
```

The client wraps every backend failure in a `BackendApiException`; `ApiExceptionHandler` maps it to
the status above and logs the underlying cause. Backend error details are logged, not returned to
the caller. If any page fails, the whole request fails: no partial history is returned.

## Configuration

`src/main/resources/application.properties`:

```properties
backend.api.base-url=https://jsonmock.hackerrank.com/api/
spring.http.clients.connect-timeout=5s
spring.http.clients.read-timeout=10s
```

## Project layout

| Path | Purpose |
|------|---------|
| `controller/ArticleController` | `GET /api/authorHistory` |
| `exception/` | `BackendApiException` and `ApiExceptionHandler` (maps failures to 502 / 504) |
| `service/ArticleService` | Business rules and pagination |
| `client/AuthorHistoryClient` | Calls the two backend endpoints via Spring `RestClient` |
| `model/` | `PagedResponse<T>` (generic page envelope), `User`, `Article` |
| `Dockerfile` | Two-stage build: packages the jar with Java 21, runs it on a Java 21 runtime as a non-root user |
| `testData/` | Sample backend responses used as reference while building |

## Tests

```bash
./mvnw test
```

- `ArticleServiceTest`: business rules with a mocked client (title / story_title fallback,
  blank and whitespace-only values, rejected authors and pages, pagination, starting page, empty
  or missing backend responses).
- `AuthorHistoryClientTest`: backend 4xx / 5xx, timeouts, connection failures and unreadable
  bodies become `BackendApiException`, using `MockRestServiceServer`.
- `ArticleControllerTest`: the endpoint's success response and its 400 / 502 / 504 problem details.

## AI tools used

- **Claude Code** (Anthropic, Claude Opus 5.5) in VS Code: project scaffolding, client, models,
  service implementation, unit tests and this README, directed and reviewed throughout the
  recorded session.

## Known limitations

- **`about` field is not stored.** The spec says to store the `about` value when it is not empty,
  but never says where, and the return value is only the history array. The value is fetched and
  checked but not used; there is a `TODO` in `ArticleService`. This is pending clarification.
- **No retries, circuit breaker or caching.** A backend failure fails the request immediately
  (502 / 504); every request goes to the backend.
- **Pages are fetched one after another**, so authors with many pages make one request per page.
- **Unknown authors return an empty array**, not a 404.
- **A page past the last page returns an empty array**, e.g. `page=2` for an author with one page.
- **Only the first user record is read** from `article_users`, since a username lookup is
  expected to match one user.
