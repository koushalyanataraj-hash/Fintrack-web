
package com.fintrack.fintrack_web;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RecurringTransactionHistoryService {

    private final JdbcTemplate jdbcTemplate;

    public RecurringTransactionHistoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<RecurringTransactionHistory> getAllHistory() {

        String sql = """
                SELECT *
                FROM recurring_transaction_history
                ORDER BY transaction_date DESC, history_id DESC
                """;

        return jdbcTemplate.query(sql, this::mapHistory);
    }

    public List<RecurringTransactionHistory> getFilteredHistory(
            String search,
            String type,
            LocalDate fromDate,
            LocalDate toDate) {

        StringBuilder sql = new StringBuilder("""
                SELECT *
                FROM recurring_transaction_history
                WHERE 1 = 1
                """);

        List<Object> parameters = new ArrayList<>();

        // Search description or category
        if (search != null && !search.isBlank()) {
            sql.append("""
                    AND (
                        description LIKE ?
                        OR category LIKE ?
                    )
                    """);

            String keyword = "%" + search.trim() + "%";

            parameters.add(keyword);
            parameters.add(keyword);
        }

        // Filter transaction type
        if (type != null && !type.isBlank()
                && !type.equalsIgnoreCase("All")) {

            sql.append(" AND transaction_type = ? ");
            parameters.add(type);
        }

        // Filter starting date
        if (fromDate != null) {
            sql.append(" AND transaction_date >= ? ");
            parameters.add(Date.valueOf(fromDate));
        }

        // Filter ending date
        if (toDate != null) {
            sql.append(" AND transaction_date <= ? ");
            parameters.add(Date.valueOf(toDate));
        }

        sql.append("""
                ORDER BY transaction_date DESC, history_id DESC
                """);

        return jdbcTemplate.query(
                sql.toString(),
                this::mapHistory,
                parameters.toArray()
        );
    }

    private RecurringTransactionHistory mapHistory(
            java.sql.ResultSet rs,
            int rowNum) throws java.sql.SQLException {

        RecurringTransactionHistory history =
                new RecurringTransactionHistory();

        history.setHistoryId(rs.getInt("history_id"));

        int recurringId = rs.getInt("recurring_id");

        history.setRecurringId(
                rs.wasNull() ? null : recurringId
        );

        history.setTransactionType(
                rs.getString("transaction_type")
        );

        history.setAmount(
                rs.getBigDecimal("amount")
        );

        history.setDescription(
                rs.getString("description")
        );

        history.setCategory(
                rs.getString("category")
        );

        history.setAccount(
                rs.getString("account")
        );

        Date transactionDate = rs.getDate("transaction_date");

        if (transactionDate != null) {
            history.setTransactionDate(
                    transactionDate.toLocalDate()
            );
        }

        history.setNotes(rs.getString("notes"));

        return history;
    }
}
