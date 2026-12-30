package com.yuganji.generator.db;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.hibernate.ddl-auto=none"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Sql(statements = "create table history (id integer primary key, fid integer, type text, ip text, " +
        "last_modified integer, msg text, detail text, error text)")
class HistoryRepositoryTest {

    @Autowired
    private HistoryRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    private void save(int fid, String detail) {
        jdbc.update("insert into history (fid, type, ip, last_modified, detail) " +
                "values (?, 'logger', '127.0.0.1', 0, ?)", fid, detail);
    }

    private History latest() {
        PageRequest page = PageRequest.of(0, 1, Sort.Direction.DESC, "id");
        return repository.findAll(page).getContent().get(0);
    }

    @Test
    void previousDetailCanBeOnAnotherPageAndSkipsUnrelatedRows() {
        save(1, "first");
        save(1, "previous");
        save(1, null);
        save(2, "other logger");
        save(1, "current");

        assertThat(latest().getLast()).isEqualTo("previous");
    }

    @Test
    void firstRevisionHasNoPreviousDetail() {
        save(2, "other logger");
        save(1, "first");

        assertThat(latest().getLast()).isNull();
    }

    @Test
    void entryWithoutDetailHasNothingToCompare() {
        save(1, "first");
        save(1, null);

        assertThat(latest().getLast()).isNull();
    }
}
