package com.globox.imdb.importer;

@FunctionalInterface
public interface RowConsumer {
    void accept(String[] columns) throws Exception;
}
