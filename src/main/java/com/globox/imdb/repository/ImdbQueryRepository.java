package com.globox.imdb.repository;

import com.globox.imdb.model.dto.BestTitleOfYear;
import com.globox.imdb.model.dto.DirectorWriterTitle;
import com.globox.imdb.model.dto.TitleSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ImdbQueryRepository {
    private final JdbcTemplate jdbcTemplate;

    public List<DirectorWriterTitle> findTitlesWhereDirectorIsAliveWriter(int limit, int offset) {
        String DIRECTOR_WRITER_ALIVE_QUERY = """
                SELECT t.tconst, t.primary_title, t.title_type, t.start_year, n.nconst, n.primary_name
                FROM title_director d
                JOIN title_writer w ON w.tconst = d.tconst AND w.nconst = d.nconst
                JOIN name n ON n.nconst = d.nconst
                JOIN title t ON t.tconst = d.tconst
                WHERE n.death_year IS NULL
                ORDER BY d.tconst, d.nconst
                LIMIT ? OFFSET ?
                """;
        return this.jdbcTemplate.query(DIRECTOR_WRITER_ALIVE_QUERY, DIRECTOR_WRITER_MAPPER, limit, offset);
    }

    public List<TitleSummary> findCommonTitles(String actor1, String actor2, int limit, int offset) {
        String COMMON_TITLES_QUERY = """
                SELECT DISTINCT t.tconst, t.primary_title, t.title_type, t.start_year
                FROM title_actor a1
                JOIN title_actor a2 ON a2.tconst = a1.tconst
                JOIN title t ON t.tconst = a1.tconst
                WHERE a1.nconst = ? AND a2.nconst = ?
                ORDER BY t.tconst
                LIMIT ? OFFSET ?
                """;
        return this.jdbcTemplate.query(COMMON_TITLES_QUERY, TITLE_SUMMARY_MAPPER, actor1, actor2, limit, offset);
    }

    public List<BestTitleOfYear> findBestTitlesByGenrePerYear(String genreUpperCase, int limit, int offset) {
        String BEST_TITLE_PER_YEAR_QUERY = """
                SELECT release_year, tconst, primary_title, num_votes, avg_rating
                FROM genre_year_best
                WHERE genre = ?
                ORDER BY release_year
                LIMIT ? OFFSET ?
                """;
        return this.jdbcTemplate.query(BEST_TITLE_PER_YEAR_QUERY, BEST_TITLE_MAPPER, genreUpperCase, limit, offset);
    }

    private final RowMapper<TitleSummary> TITLE_SUMMARY_MAPPER =
            (rs, rowNum) -> new TitleSummary(
                    rs.getString("tconst"),
                    rs.getString("primary_title"),
                    rs.getString("title_type"),
                    getInteger(rs, "start_year")
            );

    private final RowMapper<DirectorWriterTitle> DIRECTOR_WRITER_MAPPER =
            (rs, rowNum) -> new DirectorWriterTitle(
                    rs.getString("tconst"),
                    rs.getString("primary_title"),
                    rs.getString("title_type"),
                    getInteger(rs, "start_year"),
                    rs.getString("nconst"),
                    rs.getString("primary_name")
            );

    private final RowMapper<BestTitleOfYear> BEST_TITLE_MAPPER =
            (rs, rowNum) -> new BestTitleOfYear(
                    this.getInteger(rs, "release_year"),
                    rs.getString("tconst"),
                    rs.getString("primary_title"),
                    this.getInteger(rs, "num_votes"),
                    this.getDouble(rs, "avg_rating")
            );

    private Integer getInteger(ResultSet rs, String column) throws SQLException {
        final int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private Double getDouble(ResultSet rs, String column) throws SQLException {
        final double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }
}
