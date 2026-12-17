
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class BudgetAlertService {

    private final JdbcTemplate jdbcTemplate;
    private final NotificationService notificationService;

    public BudgetAlertService(
            JdbcTemplate jdbcTemplate,
            NotificationService notificationService) {
        this.jdbcTemplate = jdbcTemplate;
        this.notificationService = notificationService;
    }

    public void checkAlerts(int userId, String category,
            int month, int year) {

        if (category == null || category.isBlank()) {
            return;
        }

        String budgetSql = """
                SELECT budget_id, category, budget_amount
                FROM budgets
                WHERE user_id = ?
                AND LOWER(TRIM(category)) = LOWER(TRIM(?))
                AND budget_month = ?
                AND budget_year = ?
                """;

        List<BudgetAlertData> budgets = jdbcTemplate.query(
                budgetSql,
                (rs, rowNum) -> new BudgetAlertData(
                        rs.getInt("budget_id"),
                        rs.getString("category"),
                        rs.getBigDecimal("budget_amount")
                ),
                userId, category, month, year
        );

        for (BudgetAlertData budget : budgets) {

            String spendingSql = """
                    SELECT COALESCE(SUM(amount), 0)
                    FROM expenses
                    WHERE user_id = ?
                    AND LOWER(TRIM(category)) = LOWER(TRIM(?))
                    AND MONTH(expense_date) = ?
                    AND YEAR(expense_date) = ?
                    """;

            BigDecimal spent = jdbcTemplate.queryForObject(
                    spendingSql,
                    BigDecimal.class,
                    userId,
                    budget.category(),
                    month,
                    year
            );

            if (spent == null || budget.amount() == null
                    || budget.amount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal eightyPercent =
                    budget.amount().multiply(new BigDecimal("0.80"));

            String formattedSpent = spent.setScale(2,
                    java.math.RoundingMode.HALF_UP).toPlainString();

            String formattedBudget = budget.amount().setScale(2,
                    java.math.RoundingMode.HALF_UP).toPlainString();

            if (spent.compareTo(eightyPercent) >= 0) {
                notificationService.addNotificationOnce(
                        userId,
                        "BUDGET_" + budget.id() + "_80",
                        "Budget Warning",
                        budget.category() + " spending has reached 80% or more. "
                                + "Spent: ₹" + formattedSpent
                                + " / Budget: ₹" + formattedBudget,
                        "BUDGET"
                );
            }

            if (spent.compareTo(budget.amount()) >= 0) {
                notificationService.addNotificationOnce(
                        userId,
                        "BUDGET_" + budget.id() + "_100",
                        "Budget Limit Reached",
                        budget.category() + " spending has reached or exceeded "
                                + "the budget. Spent: ₹" + formattedSpent
                                + " / Budget: ₹" + formattedBudget,
                        "BUDGET"
                );
            }
        }
    }

    public void checkAlerts(int userId, String category, LocalDate date) {
        if (date == null) {
            return;
        }

        checkAlerts(userId, category,
                date.getMonthValue(), date.getYear());
    }

    private record BudgetAlertData(
            int id,
            String category,
            BigDecimal amount) {
    }
}
