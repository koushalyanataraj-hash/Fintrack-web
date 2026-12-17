
package com.fintrack.fintrack_web;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Service
public class BackupService {

    private final DataSource dataSource;
    private final Environment environment;

    private static final String RESTORE_TEST_DATABASE =
            "fintrack_restore_trial";

    private final Path backupDirectory = Paths.get(
            System.getProperty("user.home"),
            "Documents",
            "FinTrack_Backups"
    );

    public BackupService(
            DataSource dataSource,
            Environment environment) {

        this.dataSource = dataSource;
        this.environment = environment;
    }

    // FIND MYSQL EXECUTABLE
    private String getMysqlExecutable(String executable) {

        Path path = Paths.get(
                "C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin",
                executable + ".exe"
        );

        return Files.exists(path)
                ? path.toString()
                : executable;
    }

    // CREATE MYSQL CREDENTIAL FILE
    private Path createCredentialsFile() throws IOException {

        String username = environment.getProperty(
                "spring.datasource.username"
        );

        String password = environment.getProperty(
                "spring.datasource.password"
        );

        if (username == null || password == null) {
            throw new IllegalStateException(
                    "Database credentials are missing."
            );
        }

        Files.createDirectories(backupDirectory);

        Path optionFile = Files.createTempFile(
                backupDirectory,
                "mysql-options-",
                ".cnf"
        );

        String content =
                "[client]\n" +
                "user=\"" + escapeOption(username) + "\"\n" +
                "password=\"" + escapeOption(password) + "\"\n" +
                "host=localhost\n" +
                "port=3306\n" +
                "default-character-set=utf8mb4\n";

        Files.writeString(optionFile, content);

        return optionFile;
    }

    private String escapeOption(String value) {

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"");
    }

    // GET DATABASE NAME
    private String getDatabaseName() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            String databaseName = connection.getCatalog();

            if (databaseName == null || databaseName.isBlank()) {
                throw new IOException(
                        "Database name could not be identified."
                );
            }

            return databaseName;
        }
    }

    // CREATE DATABASE BACKUP
    public Path createBackup() throws Exception {

        Files.createDirectories(backupDirectory);

        Path credentialsFile = createCredentialsFile();
        Path backupFile = null;
        Path logFile = null;

        try {

            String databaseName = getDatabaseName();

            String timestamp = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
            );

            backupFile = backupDirectory.resolve(
                    "fintrack_backup_" + timestamp + ".sql"
            );

            ProcessBuilder builder = new ProcessBuilder(
                    getMysqlExecutable("mysqldump"),

                    "--defaults-extra-file=" + credentialsFile,

                    "--no-tablespaces",
                    "--single-transaction",
                    "--skip-lock-tables",
                    "--skip-add-locks",

                    databaseName,

                    "--result-file=" + backupFile.toAbsolutePath()
            );

            builder.redirectErrorStream(true);

            logFile = Files.createTempFile(
                    backupDirectory,
                    "backup-log-",
                    ".txt"
            );

            builder.redirectOutput(logFile.toFile());

            Process process = builder.start();

            int exitCode = process.waitFor();

            if (exitCode != 0) {

                String error = Files.readString(logFile);

                throw new IOException(
                        "Backup failed: " + error
                );
            }

            if (!Files.exists(backupFile)
                    || Files.size(backupFile) == 0) {

                throw new IOException(
                        "Backup file is empty."
                );
            }

            return backupFile;

        } catch (Exception e) {

            if (backupFile != null) {
                Files.deleteIfExists(backupFile);
            }

            throw e;

        } finally {

            Files.deleteIfExists(credentialsFile);

            if (logFile != null) {
                Files.deleteIfExists(logFile);
            }
        }
    }

    // GET AVAILABLE BACKUPS
    public List<Path> getBackups() throws IOException {

        Files.createDirectories(backupDirectory);

        try (Stream<Path> files = Files.list(backupDirectory)) {

            return files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName()
                            .toString()
                            .toLowerCase(Locale.ROOT)
                            .endsWith(".sql"))
                    .sorted(Comparator.reverseOrder())
                    .toList();
        }
    }

    // CHECK SQL FILE BEFORE RESTORATION
    private void validateBackupFile(Path backupFile)
            throws IOException {

        if (backupFile == null
                || !Files.isRegularFile(backupFile)) {

            throw new IOException(
                    "Backup file not found."
            );
        }

        if (!backupFile.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT)
                .endsWith(".sql")) {

            throw new IOException(
                    "Only SQL files are supported."
            );
        }

        if (Files.size(backupFile) == 0) {
            throw new IOException(
                    "The selected backup file is empty."
            );
        }

        // Reject database creation or database switching commands.
        try (Stream<String> lines = Files.lines(backupFile)) {

            boolean unsafeCommand = lines.anyMatch(line ->
                    line.matches(
                            "(?i)^\\s*(CREATE\\s+DATABASE\\b|USE\\s+.*)"
                    )
            );

            if (unsafeCommand) {
                throw new IOException(
                        "This backup contains database creation "
                        + "or database switching commands. "
                        + "Create a fresh FinTrack backup first."
                );
            }
        }
    }

    // RESTORE ONLY INTO TEST DATABASE
    public void restoreBackup(Path backupFile) throws Exception {

        validateBackupFile(backupFile);

        Path credentialsFile = createCredentialsFile();
        Path logFile = null;

        try {

            ProcessBuilder builder = new ProcessBuilder(
                    getMysqlExecutable("mysql"),

                    "--defaults-extra-file=" + credentialsFile,

                    "--database=" + RESTORE_TEST_DATABASE
            );

            builder.redirectErrorStream(true);
            builder.redirectInput(backupFile.toFile());

            logFile = Files.createTempFile(
                    backupDirectory,
                    "restore-log-",
                    ".txt"
            );

            builder.redirectOutput(logFile.toFile());

            Process process = builder.start();

            int exitCode = process.waitFor();

            if (exitCode != 0) {

                String error = Files.readString(logFile);

                throw new IOException(
                        "Restore failed: " + error
                );
            }

        } finally {

            Files.deleteIfExists(credentialsFile);

            if (logFile != null) {
                Files.deleteIfExists(logFile);
            }
        }
    }

    // GET BACKUP DIRECTORY
    public Path getBackupDirectory() {

        return backupDirectory;
    }
}
