package com.globox.imdb;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "imdb.import.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:globoximdb-test;DB_CLOSE_DELAY=-1"
})
class GloboxImdbApplicationTests {

    @Test
    void contextLoads() {
    }
}
