package com.github.spacemex.customplugin.feature.jobs.storage;

import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.PlayerJobProfile;
import com.github.spacemex.customplugin.core.database.DatabaseService;
import com.github.spacemex.customplugin.core.database.DatabaseType;
import org.bukkit.NamespacedKey;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@SuppressWarnings("all")
public final class JobRepository {

    private static final int SCHEMA_VERSION = 2;
    private final DatabaseService database;

    public JobRepository(DatabaseService database) {
        this.database = database;
    }

    public void initialize() throws SQLException {
        database.execute(connection -> {

            try (var statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS
                        customplugin_schema_versions (
                            feature VARCHAR(64) PRIMARY KEY,
                            version INTEGER NOT NULL
                        )
                        """);
            }

            int version = 0;

            try (var statement = connection.prepareStatement("""
                    SELECT version
                    FROM customplugin_schema_versions
                    WHERE feature = ?
                    """)) {

                statement.setString(1, "jobs");

                try (var result = statement.executeQuery()) {
                    if (result.next()) {
                        version = result.getInt("version");
                    }
                }
            }

            if (version > SCHEMA_VERSION) {
                throw new SQLException("Unsupported Jobs schema version: " + version);
            }

            try (var statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS
                        customplugin_player_jobs (
                            player_uuid VARCHAR(36) NOT NULL,
                            job_id VARCHAR(255) NOT NULL,
                            job_level INTEGER NOT NULL,
                            experience BIGINT NOT NULL,
                            active BOOLEAN NOT NULL,
                            PRIMARY KEY (player_uuid, job_id)
                        )
                        """);
            }

            if (version < 2) {
                migrateToVersion2(connection);
            }

            if (version == 0) {
                try (var statement = connection.prepareStatement("""
                        INSERT INTO customplugin_schema_versions
                            (feature, version)
                        VALUES (?, ?)
                        """)) {

                    statement.setString(1, "jobs");
                    statement.setInt(2, SCHEMA_VERSION);
                    statement.executeUpdate();
                }
            } else if (version < SCHEMA_VERSION) {
                try (var statement = connection.prepareStatement("""
                        UPDATE customplugin_schema_versions
                        SET version = ?
                        WHERE feature = ?
                        """)) {

                    statement.setInt(1, SCHEMA_VERSION);
                    statement.setString(2, "jobs");
                    statement.executeUpdate();
                }
            }

            return null;
        });
    }

    public CompletableFuture<PlayerJobProfile> load(UUID playerId) {
        return database.executeAsync(connection -> {
            Map<NamespacedKey, JobProgress> jobs = new HashMap<>();

            try (var statement = connection.prepareStatement("""
                    SELECT job_id, job_level, experience, active, highest_level
                    FROM customplugin_player_jobs
                    WHERE player_uuid = ?
                    """)) {
                statement.setString(1, playerId.toString());

                try (var result = statement.executeQuery()) {
                    while (result.next()) {
                        String rawId = result.getString("job_id");

                        NamespacedKey jobId = NamespacedKey.fromString(rawId);

                        if (jobId == null) {
                            throw new SQLException("Invalid stored job ID: " + rawId);
                        }

                        JobProgress progress = new JobProgress(
                                result.getInt("job_level"),
                                result.getLong("experience"),
                                result.getBoolean("active"),
                                result.getInt("highest_level")
                        );

                        jobs.put(jobId, progress);
                    }
                }
            }
            return new PlayerJobProfile(playerId, jobs);
        });
    }

    public CompletableFuture<Void> save(Collection<PlayerJobProfile> profiles) {
        return database.executeAsync(connection -> {
            connection.setAutoCommit(false);

            try (var statement = connection.prepareStatement(getUpsertQuery())) {
                for (PlayerJobProfile profile : profiles) {
                    for (var entry : profile.jobs().entrySet()) {
                        JobProgress progress = entry.getValue();

                        statement.setString(1, profile.playerId().toString());
                        statement.setString(2, entry.getKey().toString());
                        statement.setInt(3, progress.level());
                        statement.setLong(4, progress.experience());
                        statement.setBoolean(5, progress.active());
                        statement.setInt(6, progress.highestLevel());
                        statement.setInt(7, progress.level());
                        statement.setLong(8, progress.experience());
                        statement.setBoolean(9, progress.active());
                        statement.setInt(10, progress.highestLevel());
                        statement.addBatch();
                    }
                }

                statement.executeBatch();
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackExe) {
                    e.addSuppressed(rollbackExe);
                }
                throw e;
            }

            return null;
        });
    }

    private String getUpsertQuery() {
        String insert = """
                INSERT INTO customplugin_player_jobs
                (
                    player_uuid,
                    job_id,
                    job_level,
                    experience,
                    active,
                    highest_level
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        if (database.getType() == DatabaseType.SQLITE) {
            return insert + """
                    ON CONFLICT (player_uuid, job_id)
                    DO UPDATE SET
                        job_level = ?,
                        experience = ?,
                        active = ?,
                        highest_level = ?
                    """;
        }

        return insert + """
                ON DUPLICATE KEY UPDATE
                    job_level = ?,
                    experience = ?,
                    active = ?,
                    highest_level = ?
                """;
    }

    private void migrateToVersion2(Connection connection) throws SQLException {
        boolean columnExists = false;

        try (var statement = connection.createStatement();
             var result = statement.executeQuery("""
                     SELECT *
                     FROM customplugin_player_jobs
                     WHERE 1 = 0
                     """)) {

            var metadata = result.getMetaData();

            for (int i = 1; i <= metadata.getColumnCount(); i++) {
                if (metadata.getColumnName(i).equalsIgnoreCase("highest_level")) {
                    columnExists = true;
                    break;
                }
            }
        }

        try (var statement = connection.createStatement()) {

            if (!columnExists) {
                statement.executeUpdate("""
                        ALTER TABLE customplugin_player_jobs
                        ADD COLUMN highest_level INTEGER NOT NULL DEFAULT 0
                        """);
            }

            // Initialize existing progression records.
            statement.executeUpdate("""
                    UPDATE customplugin_player_jobs
                    SET highest_level = job_level
                    WHERE highest_level < job_level
                    """);
        }
    }
}
