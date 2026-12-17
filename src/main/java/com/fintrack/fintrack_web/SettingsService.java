
package com.fintrack.fintrack_web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class SettingsService {

    private final JdbcTemplate jdbcTemplate;

    public SettingsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String getUsername(int userId) {
        return jdbcTemplate.queryForObject(
            "SELECT username FROM users WHERE user_id = ?",
            String.class,
            userId
        );
    }

    public boolean usernameExists(String username, int userId) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM users WHERE username = ? AND user_id != ?",
            Integer.class,
            username,
            userId
        );

        return count != null && count > 0;
    }

    public void updateUsername(int userId, String username) {
        jdbcTemplate.update(
            "UPDATE users SET username = ? WHERE user_id = ?",
            username,
            userId
        );
    }

    public String getPasswordHash(int userId) {
        return jdbcTemplate.queryForObject(
            "SELECT password_hash FROM users WHERE user_id = ?",
            String.class,
            userId
        );
    }

    public String getPasswordSalt(int userId) {
        return jdbcTemplate.queryForObject(
            "SELECT password_salt FROM users WHERE user_id = ?",
            String.class,
            userId
        );
    }

    public void updatePassword(int userId, String hash, String salt) {
        jdbcTemplate.update(
            "UPDATE users SET password_hash = ?, password_salt = ? WHERE user_id = ?",
            hash,
            salt,
            userId
        );
    }
}
