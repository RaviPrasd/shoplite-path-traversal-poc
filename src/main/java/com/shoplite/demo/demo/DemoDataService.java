package com.shoplite.demo.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;

@Service
public class DemoDataService {

    static final String ALICE_ACCOUNT = "7c9e6679-7425-40de-944b-e07fc1f90ae7";
    static final String BOB_ACCOUNT = "b3f1a2c4-58d2-4e1a-9c3b-2f6d8e9a0b17";

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final DemoFlags flags;
    private final String aliceSeedPassword;
    private final String bobSeedPassword;

    public DemoDataService(
            DataSource dataSource,
            JdbcTemplate jdbc,
            PasswordEncoder encoder,
            DemoFlags flags,
            @Value("${demo.alice-password}") String aliceSeedPassword,
            @Value("${demo.bob-password}") String bobSeedPassword) {

        this.dataSource = dataSource;
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.flags = flags;
        this.aliceSeedPassword = aliceSeedPassword;
        this.bobSeedPassword = bobSeedPassword;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        reset();
    }

    public synchronized void reset() {
        new ResourceDatabasePopulator(
                new ClassPathResource("db/schema.sql"),
                new ClassPathResource("db/seed.sql")).execute(dataSource);

        insertUser("alice", ALICE_ACCOUNT, aliceSeedPassword);
        insertUser("bob", BOB_ACCOUNT, bobSeedPassword);

        flags.resetToDefaults();
    }

    private void insertUser(String username, String accountId, String password) {
        jdbc.update(
                "INSERT INTO users (username, password, enabled, account_id) VALUES (?, ?, TRUE, ?)",
                username, encoder.encode(password), accountId);

        jdbc.update(
                "INSERT INTO authorities (username, authority) VALUES (?, 'ROLE_USER')",
                username);
    }
}
