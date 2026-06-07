package com.globox.imdb.importer;

import com.globox.imdb.config.ImportProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Component
@RequiredArgsConstructor
@Slf4j
public class ImdbImporter implements ApplicationRunner {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final ImportProperties importProperties;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!this.importProperties.isEnabled()) {
            log.info("IMDB import disabled (imdb.import.enabled=false); serving existing database.");
            return;
        }
        if (!this.importProperties.isRecreate() && this.alreadyPopulated()) {
            log.info("IMDB tables already populated and recreate=false; skipping import.");
            return;
        }
        final Path sourceDir = Path.of(this.importProperties.getSourcePath()).toAbsolutePath().normalize();
        log.info("IMDB import starting from {}", sourceDir);
        final Instant startedAt = Instant.now();
        this.recreateSchema();
        try (Connection connection = this.dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                final long names = this.loadNames(connection, sourceDir.resolve("name.basics.tsv"));
                final long titles = this.loadTitlesAndGenres(connection, sourceDir.resolve("title.basics.tsv"));
                final long ratings = this.loadRatings(connection, sourceDir.resolve("title.ratings.tsv"));
                final long crew = this.loadCrew(connection, sourceDir.resolve("title.crew.tsv"));
                final long actors = this.loadActors(connection, sourceDir.resolve("title.principals.tsv"));
                connection.commit();
                log.info("Loaded rows -> names={}, titles={}, ratings={}, crew(titles)={}, actor-credits={}",
                        names, titles, ratings, crew, actors);
            } catch (RuntimeException | SQLException e) {
                connection.rollback();
                throw e;
            }
        }
        this.createIndexes();
        this.populateSummaries();
        final long elapsedMs = Duration.between(startedAt, Instant.now()).toMillis();
        log.info("IMDB import finished in {} ms", elapsedMs);
    }

    private boolean alreadyPopulated() {
        try {
            final Integer count = this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM title", Integer.class);
            return count != null && count > 0;
        } catch (DataAccessException tableMissing) {
            return false;
        }
    }

    private void recreateSchema() {
        log.info("Recreating schema");
        ImdbSchema.DROP_STATEMENTS.forEach(this.jdbcTemplate::execute);
        ImdbSchema.CREATE_STATEMENTS.forEach(this.jdbcTemplate::execute);
    }

    private long loadNames(Connection connection, Path file) throws SQLException {
        final String sql = "INSERT INTO name (nconst, primary_name, birth_year, death_year) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            final BatchWriter writer = new BatchWriter(ps, this.importProperties.getBatchSize());
            TsvReader.forEachRow(file, 4, cols -> {
                ps.setString(1, cols[0]);
                ps.setString(2, TsvReader.nullable(cols[1]));
                this.setIntOrNull(ps, 3, TsvReader.parseIntOrNull(cols[2]));
                this.setIntOrNull(ps, 4, TsvReader.parseIntOrNull(cols[3]));
                writer.add();
            });
            writer.flush();
            log.info("Loaded {} names from {}", writer.total(), file.getFileName());
            return writer.total();
        }
    }

    private long loadTitlesAndGenres(Connection connection, Path file) throws SQLException {
        final String titleSql = "INSERT INTO title (tconst, title_type, primary_title, start_year) VALUES (?, ?, ?, ?)";
        final String genreSql = "INSERT INTO title_genre (tconst, genre) VALUES (?, ?)";
        try (PreparedStatement titlePs = connection.prepareStatement(titleSql);
             PreparedStatement genrePs = connection.prepareStatement(genreSql)) {
            final BatchWriter titleWriter = new BatchWriter(titlePs, this.importProperties.getBatchSize());
            final BatchWriter genreWriter = new BatchWriter(genrePs, this.importProperties.getBatchSize());
            TsvReader.forEachRow(file, 9, cols -> {
                final String tconst = cols[0];
                titlePs.setString(1, tconst);
                titlePs.setString(2, TsvReader.nullable(cols[1]));
                titlePs.setString(3, TsvReader.nullable(cols[2]));
                this.setIntOrNull(titlePs, 4, TsvReader.parseIntOrNull(cols[5]));
                titleWriter.add();
                final String genres = TsvReader.nullable(cols[8]);
                if (genres != null) {
                    for (String raw : genres.split(",")) {
                        final String genre = raw.trim().toUpperCase(Locale.ROOT);
                        if (!genre.isBlank()) {
                            genrePs.setString(1, tconst);
                            genrePs.setString(2, genre);
                            genreWriter.add();
                        }
                    }
                }
            });
            titleWriter.flush();
            genreWriter.flush();
            log.info("Loaded {} titles ({} genre links) from {}",
                    titleWriter.total(), genreWriter.total(), file.getFileName());
            return titleWriter.total();
        }
    }

    private long loadRatings(Connection connection, Path file) throws SQLException {
        final String sql = "INSERT INTO rating (tconst, avg_rating, num_votes) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            final BatchWriter writer = new BatchWriter(ps, this.importProperties.getBatchSize());
            TsvReader.forEachRow(file, 3, cols -> {
                ps.setString(1, cols[0]);
                this.setDoubleOrNull(ps, 2, TsvReader.parseDoubleOrNull(cols[1]));
                this.setIntOrNull(ps, 3, TsvReader.parseIntOrNull(cols[2]));
                writer.add();
            });
            writer.flush();
            log.info("Loaded {} ratings from {}", writer.total(), file.getFileName());
            return writer.total();
        }
    }

    private long loadCrew(Connection connection, Path file) throws SQLException {
        final String directorSql = "INSERT INTO title_director (tconst, nconst) VALUES (?, ?)";
        final String writerSql = "INSERT INTO title_writer (tconst, nconst) VALUES (?, ?)";
        try (PreparedStatement directorPs = connection.prepareStatement(directorSql);
             PreparedStatement writerPs = connection.prepareStatement(writerSql)) {
            final BatchWriter directorWriter = new BatchWriter(directorPs, this.importProperties.getBatchSize());
            final BatchWriter writerWriter = new BatchWriter(writerPs, this.importProperties.getBatchSize());
            final long[] rows = {0L};
            TsvReader.forEachRow(file, 3, cols -> {
                final String tconst = cols[0];
                addPeople(directorPs, directorWriter, tconst, cols[1]);
                addPeople(writerPs, writerWriter, tconst, cols[2]);
                rows[0]++;
            });
            directorWriter.flush();
            writerWriter.flush();
            log.info("Loaded crew for {} titles ({} director links, {} writer links) from {}",
                    rows[0], directorWriter.total(), writerWriter.total(), file.getFileName());
            return rows[0];
        }
    }

    private long loadActors(Connection connection, Path file) throws SQLException {
        final String sql = "INSERT INTO title_actor (tconst, nconst) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            final BatchWriter writer = new BatchWriter(ps, this.importProperties.getBatchSize());
            TsvReader.forEachRow(file, 4, cols -> {
                final String category = TsvReader.nullable(cols[3]);
                if (!this.isActor(category)) {
                    return;
                }
                final String nconst = TsvReader.nullable(cols[2]);
                if (nconst == null) {
                    return;
                }
                ps.setString(1, cols[0]);
                ps.setString(2, nconst);
                writer.add();
            });
            writer.flush();
            log.info("Loaded {} actor credits from {}", writer.total(), file.getFileName());
            return writer.total();
        }
    }

    private void createIndexes() {
        log.info("Creating indexes");
        ImdbSchema.INDEX_STATEMENTS.forEach(this.jdbcTemplate::execute);
    }

    private void populateSummaries() {
        log.info("Populating genre/year best-title summary");
        final int rows = this.jdbcTemplate.update(ImdbSchema.POPULATE_GENRE_YEAR_BEST);
        ImdbSchema.SUMMARY_INDEX_STATEMENTS.forEach(this.jdbcTemplate::execute);
        log.info("Populated genre_year_best with {} rows", rows);
    }

    private void addPeople(PreparedStatement ps, BatchWriter writer, String tconst, String csv) throws SQLException {
        final String normalized = TsvReader.nullable(csv);
        if (normalized == null) {
            return;
        }
        for (String raw : normalized.split(",")) {
            final String nconst = raw.trim();
            if (!nconst.isBlank()) {
                ps.setString(1, tconst);
                ps.setString(2, nconst);
                writer.add();
            }
        }
    }

    private boolean isActor(String category) {
        return "actor".equals(category) || "actress".equals(category);
    }

    private void setIntOrNull(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private void setDoubleOrNull(PreparedStatement ps, int index, Double value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DOUBLE);
        } else {
            ps.setDouble(index, value);
        }
    }
}
