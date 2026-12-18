package com.poketgym.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.sqlobject.SqlObjectPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@ApplicationScoped
public class JdbiProducer {

    @ConfigProperty(name = "poketgym.db.path", defaultValue = "data/poketgym.db")
    String dbPath;

    private HikariDataSource dataSource;

    @Produces
    @ApplicationScoped
    public Jdbi produceJdbi() {
        Path path = Path.of(dbPath).toAbsolutePath();
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to create SQLite directory: " + path.getParent(), e);
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + path);
        config.setDriverClassName("org.sqlite.JDBC");
        config.setMaximumPoolSize(4);
        config.setMinimumIdle(1);
        config.setConnectionInitSql("PRAGMA foreign_keys = ON; PRAGMA journal_mode = WAL; PRAGMA busy_timeout = 5000;");
        config.setPoolName("poketgym-sqlite-pool");

        this.dataSource = new HikariDataSource(config);
        Jdbi jdbi = Jdbi.create(this.dataSource);
        jdbi.installPlugin(new SqlObjectPlugin());
        return jdbi;
    }

    @PreDestroy
    void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
