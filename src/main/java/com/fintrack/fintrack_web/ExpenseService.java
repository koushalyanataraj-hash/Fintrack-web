
package com.fintrack.fintrack_web;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ExpenseService {

    private final JdbcTemplate jdbcTemplate;
    private final BudgetAlertService budgetAlertService;

    public ExpenseService(
            JdbcTemplate jdbcTemplate,
            BudgetAlertService budgetAlertService) {
        this.jdbcTemplate = jdbcTemplate;
        this.budgetAlertService = budgetAlertService;
    }

    // Get all expenses for the logged-in user
    public List<Expense> getAllExpenses(int userId) {

        String sql = """
                SELECT expense_id, expense_date, amount,
                       category, merchant, payment_method,
                       account, notes
                FROM expenses
                WHERE user_id = ?
                ORDER BY expense_date DESC, expense_id DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Expense expense = new Expense();

            expense.setExpenseId(rs.getInt("expense_id"));
            expense.setExpenseDate(
                    rs.getDate("expense_date").toLocalDate());
            expense.setAmount(rs.getBigDecimal("amount"));
            expense.setCategory(rs.getString("category"));
            expense.setMerchant(rs.getString("merchant"));
            expense.setPaymentMethod(rs.getString("payment_method"));
            expense.setAccount(rs.getString("account"));
            expense.setNotes(rs.getString("notes"));

            return expense;
        }, userId);
    }

    // Add expense
    public void addExpense(Expense expense, int userId) {

        String sql = """
                INSERT INTO expenses
                (user_id, expense_date, amount, category, merchant,
                 payment_method, account, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                userId,
                expense.getExpenseDate(),
                expense.getAmount(),
                expense.getCategory(),
                expense.getMerchant(),
                expense.getPaymentMethod(),
                expense.getAccount(),
                expense.getNotes()
        );

        budgetAlertService.checkAlerts(
                userId,
                expense.getCategory(),
                expense.getExpenseDate()
        );
    }

    // Get expense by ID for the logged-in user
    public Expense getExpenseById(int id, int userId) {

        String sql = """
                SELECT expense_id, expense_date, amount,
                       category, merchant, payment_method,
                       account, notes
                FROM expenses
                WHERE expense_id = ?
                AND user_id = ?
                """;

        List<Expense> expenses = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {

                    Expense expense = new Expense();

                    expense.setExpenseId(rs.getInt("expense_id"));
                    expense.setExpenseDate(
                            rs.getDate("expense_date").toLocalDate());
                    expense.setAmount(rs.getBigDecimal("amount"));
                    expense.setCategory(rs.getString("category"));
                    expense.setMerchant(rs.getString("merchant"));
                    expense.setPaymentMethod(
                            rs.getString("payment_method"));
                    expense.setAccount(rs.getString("account"));
                    expense.setNotes(rs.getString("notes"));

                    return expense;
                },
                id, userId
        );

        return expenses.isEmpty() ? null : expenses.get(0);
    }

    // Update expense
    public void updateExpense(Expense expense, int userId) {

        Expense oldExpense = getExpenseById(
                expense.getExpenseId(), userId);

        if (oldExpense == null) {
            throw new IllegalArgumentException(
                    "Expense not found.");
        }

        String sql = """
                UPDATE expenses
                SET expense_date = ?,
                    amount = ?,
                    category = ?,
                    merchant = ?,
                    payment_method = ?,
                    account = ?,
                    notes = ?
                WHERE expense_id = ?
                AND user_id = ?
                """;

        jdbcTemplate.update(
                sql,
                expense.getExpenseDate(),
                expense.getAmount(),
                expense.getCategory(),
                expense.getMerchant(),
                expense.getPaymentMethod(),
                expense.getAccount(),
                expense.getNotes(),
                expense.getExpenseId(),
                userId
        );

        // Recheck the previous category and month.
        budgetAlertService.checkAlerts(
                userId,
                oldExpense.getCategory(),
                oldExpense.getExpenseDate()
        );

        // Recheck the updated category and month.
        budgetAlertService.checkAlerts(
                userId,
                expense.getCategory(),
                expense.getExpenseDate()
        );
    }

    // Delete expense
    public void deleteExpense(int id, int userId) {

        Expense oldExpense = getExpenseById(id, userId);

        if (oldExpense == null) {
            return;
        }

        String sql = """
                DELETE FROM expenses
                WHERE expense_id = ?
                AND user_id = ?
                """;

        jdbcTemplate.update(sql, id, userId);

        // Recheck budget after deleting the expense.
        budgetAlertService.checkAlerts(
                userId,
                oldExpense.getCategory(),
                oldExpense.getExpenseDate()
        );
    }
}
