# loblaws

Loblaws coding exercise: a Spring Boot REST service that returns an author's article history,
built from the HackerRank mock APIs (`article_users` and `articles`). There is no database; all
data is fetched from those APIs at request time.

## Development session video

Complete, unedited recording of the development session (with audio):
https://drive.google.com/file/d/1uN5G17tOGo5I7oFRSlXpdPPnJwYSe9k2/view?usp=drive_link

## Requirements

- Java 21
- Internet access, both for the backend API and for the first Maven build
- Maven itself is **not** required: the project includes the Maven wrapper (`mvnw` / `mvnw.cmd`),
  which downloads the right Maven version on first use

## Local setup

```bash
git clone https://github.com/melletta/loblaws.git
cd loblaws

# build and run the tests
./mvnw clean package          # Windows: mvnw.cmd clean package

# run the application (port 8080 by default)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

If port 8080 is already in use, pass another port:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

## Usage

```
GET /api/authorHistory?author=<username>[&page=<n>]
```

| Parameter | Required | Description |
|-----------|----------|-------------|
| `author`  | yes      | Author username; returns 400 if missing |
| `page`    | no       | Page of articles to start from (default 1); every page after it up to `total_pages` is fetched as well |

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
   if `title` is null or empty use `story_title`; if both are null or empty skip the record.
3. Repeat step 2 for every page up to `total_pages`.
4. Return the history as a string array.

## Error handling

Errors are returned as [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details
(`application/problem+json`):

| Situation | Status |
|-----------|--------|
| `author` missing | 400 Bad Request |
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
| `testData/` | Sample backend responses used as reference while building |

## Tests

```bash
./mvnw test
```

- `ArticleServiceTest`: business rules with a mocked client (title / story_title fallback,
  skipped records, pagination, starting page, empty or missing backend responses).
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
- **"Empty" means empty, not blank.** A title made only of whitespace is kept.
- **No retries, circuit breaker or caching.** A backend failure fails the request immediately
  (502 / 504); every request goes to the backend.
- **No input validation beyond a missing `author`.** A blank `author` or a `page` below 1 is passed
  to the backend as-is.
- **Pages are fetched one after another**, so authors with many pages make one request per page.
- **Unknown authors return an empty array**, not a 404.
- **Only the first user record is read** from `article_users`, since a username lookup is
  expected to match one user.
