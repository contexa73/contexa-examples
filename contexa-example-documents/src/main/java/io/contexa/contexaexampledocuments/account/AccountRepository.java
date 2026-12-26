package io.contexa.contexaexampledocuments.account;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AccountRepository {

    private final JdbcClient jdbc;

    public AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Account> find(String id) {
        return jdbc.sql("select id, display_name, email, password, role from account where id = :id")
                .param("id", id).query(Account.class).optional();
    }

    public List<Account> all() {
        return jdbc.sql("select id, display_name, email, password, role from account order by sort_order")
                .query(Account.class).list();
    }
}
