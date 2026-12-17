
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class TransferService {

    private final JdbcTemplate jdbcTemplate;

    public TransferService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Transfer> getAllTransfers() {
        String sql = """
            SELECT transfer_id, transfer_date, from_account,
                   to_account, amount, notes
            FROM transfers
            ORDER BY transfer_date DESC, transfer_id DESC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Transfer transfer = new Transfer();
            transfer.setTransferId(rs.getInt("transfer_id"));
            transfer.setTransferDate(
                rs.getDate("transfer_date").toLocalDate()
            );
            transfer.setFromAccount(rs.getString("from_account"));
            transfer.setToAccount(rs.getString("to_account"));
            transfer.setAmount(rs.getBigDecimal("amount"));
            transfer.setNotes(rs.getString("notes"));
            return transfer;
        });
    }

    public List<String> getAllAccounts() {
        String sql = """
            SELECT account_name
            FROM accounts
            ORDER BY account_name
            """;

        return jdbcTemplate.query(
            sql,
            (rs, rowNum) -> rs.getString("account_name")
        );
    }

    public void addTransfer(
            java.time.LocalDate transferDate,
            String fromAccount,
            String toAccount,
            BigDecimal amount,
            String notes) {

        if (fromAccount.equals(toAccount)) {
            throw new IllegalArgumentException(
                "Source and destination accounts must be different."
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Transfer amount must be greater than zero."
            );
        }

        String sql = """
            INSERT INTO transfers
            (transfer_date, from_account, to_account, amount, notes)
            VALUES (?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(
            sql,
            Date.valueOf(transferDate),
            fromAccount,
            toAccount,
            amount,
            notes
        );
    }
}
