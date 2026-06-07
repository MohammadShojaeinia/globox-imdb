# Globox IMDB

A standalone Spring Boot application that bundles a backend and an embedded
database to answer four analytical queries over the
[IMDB dataset](https://datasets.imdbws.com/).

## Queries

The application answers the following four questions:

1. **Director = Writer (and still alive)** — all titles in which both the director
   and the writer are the same person, and that person is still alive.
2. **Titles shared by two actors** — all titles in which two given actors both
   played.
3. **Best titles per year by genre** — for a given genre, the best title of each
   year, ranked by number of votes and rating.
4. **Request count** — the number of HTTP requests this application has received
   since its last startup.

## Design overview

The main challenge of this project was to **avoid using a persistent database
server** (such as MySQL, PostgreSQL, MongoDB, etc.). Because of the volume of data
(around **11 GB**), an [H2](https://www.h2database.com/) database running in
**file mode** is used instead. The path to the H2 database file is configured via
`spring.datasource.url` in `application.properties`.

The first approach was to import and query the data using a repository-pattern
architecture, but this ran into **memory limitations**. The implementation was
therefore switched to **raw SQL queries** for both the import and the API
responses. As a result, **no increase in heap size or changes to JVM options are
needed** to run the application.

### Data model

The schema is mostly normalized across the following tables:

```
title(tconst PK, title_type, primary_title, start_year)
title_genre(tconst, genre)
name(nconst PK, primary_name, birth_year, death_year)
title_director(tconst, nconst)
title_writer(tconst, nconst)
title_actor(tconst, nconst)          -- actors / actresses only
rating(tconst PK, avg_rating, num_votes)
genre_year_best(genre, release_year, tconst, primary_title, num_votes, avg_rating)
```

There are two important considerations behind this model:

- **No strict relational constraints.** The IMDB TSV files contain orphan
  references — IDs that are used in one file but do not exist in the file that
  should define them (for example, `nm17757978` is referenced in
  `title.principals.tsv` but is missing from `name.basics.tsv`). Because of this,
  no foreign-key constraints are enforced; orphan references simply do not join.

- **The data is intentionally not fully normalized.** Query #3 (best title per
  year by genre) originally used a fully normalized design, but the query took
  around **30 seconds** to respond. To fix this, an extra denormalized table,
  `genre_year_best`, is populated during import with the genre, year, and the top
  title (and its average rating and vote count) for that genre/year, so the query
  becomes a simple indexed lookup.

## Data import

On each startup, the program decides whether to import based on two properties in
`application.properties`:

- `imdb.import.enabled` — if `false`, the import is skipped entirely and the app
  serves the existing database.
- `imdb.import.recreate` — if `true`, the tables are dropped, recreated, and
  reloaded. If `false`, the import is skipped whenever the `title` table already
  contains rows (so an existing database is reused).

When an import runs, the data is read from the IMDB TSV files located in the
directory configured by `imdb.import.source-path`. The following files are
imported:

- `name.basics.tsv`
- `title.basics.tsv`
- `title.ratings.tsv`
- `title.crew.tsv`
- `title.principals.tsv` (filtered to `actor` / `actress` credits only)

Given the ~11 GB volume, a full import takes around **15 minutes** (on the
author's machine). The data is imported **once** and then reused on every
subsequent run. After all data is loaded, the program **creates indexes** on the
tables involved in the requested queries, and finally populates the
`genre_year_best` summary table.

## Request counter

For the fourth query (number of HTTP requests since the last startup), an
`AtomicLong` lives inside `RequestMetricService`. It is created and reset to `0`
every time the program boots. The `RequestCountFilter` middleware increments it on
every incoming HTTP request.

## Tech stack

- Java 21
- Spring Boot 4.0.6 (`spring-boot-starter-web`, `spring-boot-starter-jdbc`,
  `spring-boot-starter-validation`)
- H2 (file mode) with the H2 console enabled
- Maven

## Configuration

Configured in `src/main/resources/application.properties`:

| Property | Default | Description |
|---|---|---|
| `imdb.import.enabled` | `true` | Run the import on startup. |
| `imdb.import.recreate` | `false` | Drop and recreate tables before loading. |
| `imdb.import.source-path` | `data` | Directory containing the IMDB `*.tsv` files. |
| `imdb.import.batch-size` | `10000` | Rows per JDBC batch. |
| `spring.datasource.url` | `jdbc:h2:file:./data/h2/globoximdb;DB_CLOSE_ON_EXIT=FALSE` | Path to the H2 database file. |
| `server.servlet.context-path` | `/api/v1` | Base path for all endpoints. |
| `spring.h2.console.path` | `/h2-console` | H2 web console path. |

## Build & run

```bash
# Build
mvn clean package -DskipTests

# Run
java -jar target/globox-imdb-0.0.1-SNAPSHOT.jar
```

On the first run, place the IMDB `*.tsv` files in the `data/` directory (or update
`imdb.import.source-path`) and leave `imdb.import.enabled=true`. After the data has
been imported once, you can skip the import on later runs:

```bash
java -jar target/globox-imdb-0.0.1-SNAPSHOT.jar --imdb.import.enabled=false
```

The base URL is `http://localhost:8080/api/v1`.

## API

All paths are relative to the context path `/api/v1`. List endpoints accept
`page` (default `0`) and `size` (default `10`, max `100`) query parameters.

### 1. Titles where director and writer are the same living person

```
GET /title/director-writer-alive?page=0&size=10
```

"Alive" means the person has no `deathYear` recorded in IMDB.

### 2. Titles shared by two actors

```
GET /title/shared-by-actors?actor1=nm0000138&actor2=nm0000158&page=0&size=10
```

Actors are identified by their IMDB person id (`nconst`).

### 3. Best title per year for a genre

```
GET /title/best-by-genre?genre=Drama
```

Returns the best title for each year, ranked by number of votes and average
rating.

### 4. Request count since startup

```
GET /request/count
```

Returns the number of HTTP requests handled since the process started.
