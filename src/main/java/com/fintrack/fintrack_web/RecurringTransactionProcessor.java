
package com.fintrack.fintrack_web;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecurringTransactionProcessor {

    private final JdbcTemplate jdbcTemplate;

    public RecurringTransactionProcessor(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public int processDueTransactions() {

        LocalDate today = LocalDate.now();

        String selectSql = """
                SELECT *
                FROM recurring_transactions
                WHERE is_active = 1
                  AND next_due_date <= ?
                ORDER BY recurring_id
                FOR UPDATE
                """;

        List<RecurringTransaction> dueTransactions =
                jdbcTemplate.query(selectSql, (rs, rowNum) -> {

                    RecurringTransaction transaction =
                            new RecurringTransaction();

                    transaction.setRecurringId(
                            rs.getInt("recurring_id"));

                    transaction.setTransactionType(
                            rs.getString("transaction_type"));

                    transaction.setAmount(
                            rs.getBigDecimal("amount"));

                    transaction.setDescription(
                            rs.getString("description"));

                    transaction.setCategory(
                            rs.getString("category"));

                    transaction.setAccount(
                            rs.getString("account"));

                    transaction.setPaymentMethod(
                            rs.getString("payment_method"));

                    transaction.setNotes(
                            rs.getString("notes"));

                    transaction.setFrequency(
                            rs.getString("frequency"));

                    transaction.setNextDueDate(
                            rs.getDate("next_due_date").toLocalDate());

                    transaction.setActive(
                            rs.getBoolean("is_active"));

                    return transaction;

                }, Date.valueOf(today));

        int processedCount = 0;

        for (RecurringTransaction transaction : dueTransactions) {

            LocalDate transactionDate = transaction.getNextDueDate();

            String type = transaction.getTransactionType();

            if ("Income".equalsIgnoreCase(type)) {

                String incomeSql = """
                        INSERT INTO income
                        (income_date, amount, source, category,
                         account, notes)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;

                jdbcTemplate.update(
                        incomeSql,
                        Date.valueOf(transactionDate),
                        transaction.getAmount(),
                        transaction.getDescription(),
                        transaction.getCategory(),
                        transaction.getAccount(),
                        transaction.getNotes()
                );

            } else if ("Expense".equalsIgnoreCase(type)) {

                String expenseSql = """
                        INSERT INTO expenses
                        (expense_date, amount, category, merchant,
                         payment_method, account, notes)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """;

                jdbcTemplate.update(
                        expenseSql,
                        Date.valueOf(transactionDate),
                        transaction.getAmount(),
                        transaction.getCategory(),
                        transaction.getDescription(),
                        transaction.getPaymentMethod(),
                        transaction.getAccount(),
                        transaction.getNotes()
                );

            } else {
                throw new IllegalArgumentException(
                        "Unsupported transaction type: " + type);
            }

            String historySql = """
                    INSERT INTO recurring_transaction_history
                    (recurring_id, transaction_type, amount,
                     description, category, account,
                     transaction_date, notes)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """;

            jdbcTemplate.update(
                    historySql,
                    transaction.getRecurringId(),
                    type,
                    transaction.getAmount(),
                    transaction.getDescription(),
                    transaction.getCategory(),
                    transaction.getAccount(),
                    Date.valueOf(transactionDate),
                    transaction.getNotes()
            );

            LocalDate nextDate = calculateNextDueDate(
                    transactionDate,
                    transaction.getFrequency()
            );

            String updateSql = """
                    UPDATE recurring_transactions
                    SET next_due_date = ?
                    WHERE recurring_id = ?
                    """;

            jdbcTemplate.update(
                    updateSql,
                    Date.valueOf(nextDate),
                    transaction.getRecurringId()
            );

            processedCount++;
        }

        return processedCount;
    }

    private LocalDate calculateNextDueDate(
            LocalDate currentDate,
            String frequency) {

        return switch (frequency.toLowerCase()) {
            case "daily" -> currentDate.plusDays(1);
            case "weekly" -> currentDate.plusWeeks(1);
            case "monthly" -> currentDate.plusMonths(1);
            case "yearly" -> currentDate.plusYears(1);

            default -> throw new IllegalArgumentException(
                    "Unsupported frequency: " + frequency);
        };
    }
}
