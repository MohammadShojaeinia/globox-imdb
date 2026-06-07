package com.globox.imdb.importer;

import java.sql.PreparedStatement;
import java.sql.SQLException;

final class BatchWriter implements AutoCloseable {
    private final PreparedStatement statement;
    private final int batchSize;
    private int pending;
    private long total;

    BatchWriter(PreparedStatement statement, int batchSize) {
        this.statement = statement;
        this.batchSize = batchSize;
    }

    void add() throws SQLException {
        this.statement.addBatch();
        this.pending++;
        this.total++;
        if (this.pending >= this.batchSize) {
            this.statement.executeBatch();
            this.pending = 0;
        }
    }

    void flush() throws SQLException {
        if (this.pending > 0) {
            this.statement.executeBatch();
            this.pending = 0;
        }
    }

    long total() {
        return this.total;
    }

    @Override
    public void close() throws SQLException {
        this.flush();
    }
}
