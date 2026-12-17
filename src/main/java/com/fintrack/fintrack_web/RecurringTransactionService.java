
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RecurringTransactionService {

    private final JdbcTemplate jdbcTemplate;

    public RecurringTransactionService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<RecurringTransaction> getAllTransactions() {

        String sql = """
                SELECT *
                FROM recurring_transactions
                ORDER BY next_due_date ASC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            RecurringTransaction transaction =
                    new RecurringTransaction();

            transaction.setRecurringId(rs.getInt("recurring_id"));
            transaction.setTransactionType(rs.getString("transaction_type"));
            transaction.setAmount(rs.getBigDecimal("amount"));
            transaction.setDescription(rs.getString("description"));
            transaction.setCategory(rs.getString("category"));
            transaction.setAccount(rs.getString("account"));
            transaction.setPaymentMethod(rs.getString("payment_method"));
            transaction.setNotes(rs.getString("notes"));
            transaction.setFrequency(rs.getString("frequency"));

            Date dueDate = rs.getDate("next_due_date");

            if (dueDate != null) {
                transaction.setNextDueDate(dueDate.toLocalDate());
            }

            transaction.setActive(rs.getBoolean("is_active"));

            return transaction;
        });
    }

    public void addTransaction(RecurringTransaction transaction) {

        String sql = """
                INSERT INTO recurring_transactions
                (transaction_type, amount, description, category,
                 account, payment_method, notes, frequency,
                 next_due_date, is_active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
                """;

        jdbcTemplate.update(
                sql,
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getDescription(),
                transaction.getCategory(),
                transaction.getAccount(),
                transaction.getPaymentMethod(),
                transaction.getNotes(),
                transaction.getFrequency(),
                Date.valueOf(transaction.getNextDueDate())
        );
    }

    public void deleteTransaction(int recurringId) {

        String sql = """
                DELETE FROM recurring_transactions
                WHERE recurring_id = ?
                """;

        jdbcTemplate.update(sql, recurringId);
    }

    public void updateStatus(int recurringId, boolean active) {

        String sql = """
                UPDATE recurring_transactions
                SET is_active = ?
                WHERE recurring_id = ?
                """;

        jdbcTemplate.update(sql, active, recurringId);
    }

    public BigDecimal getTotalActiveAmount() {

        String sql = """
                SELECT COALESCE(SUM(amount), 0)
                FROM recurring_transactions
                WHERE is_active = 1
                """;

        return jdbcTemplate.queryForObject(
                sql,
                BigDecimal.class
        );
    }
}
