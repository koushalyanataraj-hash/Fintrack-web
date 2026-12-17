
package com.fintrack.fintrack_web;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    private final JdbcTemplate jdbcTemplate;

    public AccountService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Account> getAllAccounts() {

        String sql = """
                SELECT account_id, account_name, account_type,
                       opening_balance, created_at
                FROM accounts
                ORDER BY account_id DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Account account = new Account();

            account.setAccountId(rs.getInt("account_id"));
            account.setAccountName(rs.getString("account_name"));
            account.setAccountType(rs.getString("account_type"));
            account.setOpeningBalance(
                    rs.getBigDecimal("opening_balance"));

            if (rs.getTimestamp("created_at") != null) {
                account.setCreatedAt(
                        rs.getTimestamp("created_at").toLocalDateTime());
            }

            return account;
        });
    }

    public Account getAccountById(int id) {

        String sql = """
                SELECT account_id, account_name, account_type,
                       opening_balance, created_at
                FROM accounts
                WHERE account_id = ?
                """;

        List<Account> accounts = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {

                    Account account = new Account();

                    account.setAccountId(rs.getInt("account_id"));
                    account.setAccountName(rs.getString("account_name"));
                    account.setAccountType(rs.getString("account_type"));
                    account.setOpeningBalance(
                            rs.getBigDecimal("opening_balance"));

                    if (rs.getTimestamp("created_at") != null) {
                        account.setCreatedAt(
                                rs.getTimestamp("created_at").toLocalDateTime());
                    }

                    return account;
                },
                id
        );

        return accounts.isEmpty() ? null : accounts.get(0);
    }

    public void addAccount(Account account) {

        String sql = """
                INSERT INTO accounts
                (account_name, account_type, opening_balance)
                VALUES (?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                account.getAccountName(),
                account.getAccountType(),
                account.getOpeningBalance()
        );
    }

    public void updateAccount(Account account) {

        String sql = """
                UPDATE accounts
                SET account_name = ?,
                    account_type = ?,
                    opening_balance = ?
                WHERE account_id = ?
                """;

        jdbcTemplate.update(
                sql,
                account.getAccountName(),
                account.getAccountType(),
                account.getOpeningBalance(),
                account.getAccountId()
        );
    }

    public void deleteAccount(int id) {

        String sql = "DELETE FROM accounts WHERE account_id = ?";

        jdbcTemplate.update(sql, id);
    }
}
