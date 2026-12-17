
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class BudgetService {

    private final JdbcTemplate jdbcTemplate;
    private final BudgetAlertService budgetAlertService;

    public BudgetService(
            JdbcTemplate jdbcTemplate,
            BudgetAlertService budgetAlertService) {
        this.jdbcTemplate = jdbcTemplate;
        this.budgetAlertService = budgetAlertService;
    }

    public List<Budget> getAllBudgets(int userId) {

        String sql = """
            SELECT b.budget_id, b.category, b.budget_amount,
                   b.budget_month, b.budget_year,
                   COALESCE(
                       (SELECT SUM(e.amount)
                        FROM expenses e
                        WHERE LOWER(TRIM(e.category)) =
                              LOWER(TRIM(b.category))
                        AND MONTH(e.expense_date) = b.budget_month
                        AND YEAR(e.expense_date) = b.budget_year
                        AND e.user_id = b.user_id),
                       0
                   ) AS spent_amount
            FROM budgets b
            WHERE b.user_id = ?
            ORDER BY b.budget_year DESC, b.budget_month DESC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Budget budget = new Budget();
            budget.setBudgetId(rs.getInt("budget_id"));
            budget.setCategory(rs.getString("category"));
            budget.setBudgetAmount(rs.getBigDecimal("budget_amount"));
            budget.setBudgetMonth(rs.getInt("budget_month"));
            budget.setBudgetYear(rs.getInt("budget_year"));
            budget.setSpentAmount(rs.getBigDecimal("spent_amount"));
            return budget;
        }, userId);
    }

    public void addBudget(
            int userId,
            String category,
            BigDecimal amount,
            int month,
            int year) {

        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Select a category.");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Budget amount must be greater than zero.");
        }

        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Invalid month.");
        }

        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException("Invalid year.");
        }

        String sql = """
            INSERT INTO budgets
            (user_id, category, budget_amount, budget_month, budget_year)
            VALUES (?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(sql, userId, category.trim(),
                amount, month, year);

        // Check existing expenses for this newly created budget.
        budgetAlertService.checkAlerts(userId, category, month, year);
    }

    public void deleteBudget(int budgetId, int userId) {

        jdbcTemplate.update(
                "DELETE FROM budgets WHERE budget_id = ? AND user_id = ?",
                budgetId,
                userId
        );
    }
}
