
package com.fintrack.fintrack_web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Service
public class TransactionService {

    private final JdbcTemplate jdbcTemplate;

    public TransactionService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Get all transactions
    public List<Transaction> getAllTransactions(
            String type,
            LocalDate startDate,
            LocalDate endDate,
            String search) {

        String sql = """
                SELECT *
                FROM (
                    SELECT
                        income_id AS transaction_id,
                        'Income' AS transaction_type,
                        income_date AS transaction_date,
                        amount,
                        COALESCE(source, 'Income') AS description,
                        category,
                        account,
                        notes
                    FROM income

                    UNION ALL

                    SELECT
                        expense_id AS transaction_id,
                        'Expense' AS transaction_type,
                        expense_date AS transaction_date,
                        amount,
                        COALESCE(merchant, category, 'Expense') AS description,
                        category,
                        account,
                        notes
                    FROM expenses

                    UNION ALL

                    SELECT
                        transfer_id AS transaction_id,
                        'Transfer' AS transaction_type,
                        transfer_date AS transaction_date,
                        amount,
                        CONCAT(from_account, ' → ', to_account) AS description,
                        'Account Transfer' AS category,
                        from_account AS account,
                        notes
                    FROM transfers
                ) AS transactions
                WHERE (? = 'All' OR transaction_type = ?)
                  AND (? IS NULL OR transaction_date >= ?)
                  AND (? IS NULL OR transaction_date <= ?)
                  AND (
                      ? = ''
                      OR LOWER(COALESCE(description, '')) LIKE ?
                      OR LOWER(COALESCE(category, '')) LIKE ?
                      OR LOWER(COALESCE(account, '')) LIKE ?
                      OR LOWER(COALESCE(notes, '')) LIKE ?
                  )
                ORDER BY transaction_date DESC, transaction_id DESC
                """;

        String filterType = (type == null || type.isBlank())
                ? "All" : type;

        Date start = startDate == null ? null : Date.valueOf(startDate);
        Date end = endDate == null ? null : Date.valueOf(endDate);

        String keyword = search == null ? "" : search.trim().toLowerCase();
        String pattern = "%" + keyword + "%";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Transaction transaction = new Transaction();

            transaction.setTransactionId(
                    rs.getInt("transaction_id"));

            transaction.setTransactionType(
                    rs.getString("transaction_type"));

            transaction.setTransactionDate(
                    rs.getDate("transaction_date").toLocalDate());

            transaction.setAmount(
                    rs.getBigDecimal("amount"));

            transaction.setDescription(
                    rs.getString("description"));

            transaction.setCategory(
                    rs.getString("category"));

            transaction.setAccount(
                    rs.getString("account"));

            transaction.setNotes(
                    rs.getString("notes"));

            return transaction;

        }, filterType, filterType,
           start, start,
           end, end,
           keyword,
           pattern, pattern, pattern, pattern);
    }
}
