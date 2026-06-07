package com.globox.imdb.importer;

import java.util.List;

final class ImdbSchema {
    private ImdbSchema() {
    }

    public static final List<String> DROP_STATEMENTS = List.of(
            "DROP TABLE IF EXISTS genre_year_best",
            "DROP TABLE IF EXISTS title_genre",
            "DROP TABLE IF EXISTS title_director",
            "DROP TABLE IF EXISTS title_writer",
            "DROP TABLE IF EXISTS title_actor",
            "DROP TABLE IF EXISTS rating",
            "DROP TABLE IF EXISTS title",
            "DROP TABLE IF EXISTS name"
    );

    public static final List<String> CREATE_STATEMENTS = List.of(
            """
            CREATE TABLE title (
                tconst        VARCHAR(20) PRIMARY KEY,
                title_type    VARCHAR(50),
                primary_title VARCHAR(2000),
                start_year    INTEGER
            )
            """,
            """
            CREATE TABLE title_genre (
                tconst VARCHAR(20),
                genre  VARCHAR(50)
            )
            """,
            """
            CREATE TABLE name (
                nconst       VARCHAR(20) PRIMARY KEY,
                primary_name VARCHAR(500),
                birth_year   INTEGER,
                death_year   INTEGER
            )
            """,
            """
            CREATE TABLE title_director (
                tconst VARCHAR(20),
                nconst VARCHAR(20)
            )
            """,
            """
            CREATE TABLE title_writer (
                tconst VARCHAR(20),
                nconst VARCHAR(20)
            )
            """,
            """
            CREATE TABLE title_actor (
                tconst VARCHAR(20),
                nconst VARCHAR(20)
            )
            """,
            """
            CREATE TABLE rating (
                tconst     VARCHAR(20) PRIMARY KEY,
                avg_rating DOUBLE,
                num_votes  INTEGER
            )
            """,
            """
            CREATE TABLE genre_year_best (
                genre         VARCHAR(50),
                release_year  INTEGER,
                tconst        VARCHAR(20),
                primary_title VARCHAR(2000),
                num_votes     INTEGER,
                avg_rating    DOUBLE
            )
            """
    );

    public static final List<String> INDEX_STATEMENTS = List.of(
            "CREATE INDEX idx_title_genre_genre ON title_genre(genre, tconst)",
            "CREATE INDEX idx_title_director ON title_director(tconst, nconst)",
            "CREATE INDEX idx_title_writer ON title_writer(tconst, nconst)",
            "CREATE INDEX idx_title_actor_nconst ON title_actor(nconst, tconst)",
            "CREATE INDEX idx_title_actor_tconst ON title_actor(tconst, nconst)"
    );

    public static final String POPULATE_GENRE_YEAR_BEST = """
            INSERT INTO genre_year_best (genre, release_year, tconst, primary_title, num_votes, avg_rating)
            SELECT genre, release_year, tconst, primary_title, num_votes, avg_rating
            FROM (
                SELECT g.genre AS genre,
                       ty.start_year AS release_year,
                       g.tconst AS tconst,
                       ty.primary_title AS primary_title,
                       r.num_votes AS num_votes,
                       r.avg_rating AS avg_rating,
                       ROW_NUMBER() OVER (
                           PARTITION BY g.genre, ty.start_year
                           ORDER BY COALESCE(r.num_votes, 0) DESC,
                                    COALESCE(r.avg_rating, 0) DESC,
                                    g.tconst
                       ) AS rn
                FROM title_genre g
                JOIN rating r ON r.tconst = g.tconst
                JOIN title ty ON ty.tconst = g.tconst
                WHERE ty.start_year IS NOT NULL
            ) ranked
            WHERE rn = 1
            """;

    public static final List<String> SUMMARY_INDEX_STATEMENTS = List.of(
            "CREATE INDEX idx_genre_year_best ON genre_year_best(genre, release_year)"
    );
}
