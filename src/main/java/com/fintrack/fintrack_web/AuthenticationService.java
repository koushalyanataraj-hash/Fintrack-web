
package com.fintrack.fintrack_web;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final JdbcTemplate jdbcTemplate;

    public AuthenticationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Integer authenticate(String username, char[] password)
            throws Exception {

        String sql = "SELECT user_id, password_hash, password_salt " +
                     "FROM users WHERE username = ?";

        List<Map<String, Object>> users =
                jdbcTemplate.queryForList(sql, username);

        if (users.isEmpty()) {
            return null;
        }

        Map<String, Object> user = users.get(0);

        Integer userId = ((Number) user.get("user_id")).intValue();

        String storedHash = (String) user.get("password_hash");
        String storedSalt = (String) user.get("password_salt");

        boolean valid = PasswordUtil.verifyPassword(
                password, storedHash, storedSalt
        );

        return valid ? userId : null;
    }
}
