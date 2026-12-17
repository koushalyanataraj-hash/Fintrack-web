
package com.fintrack.fintrack_web;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final JdbcTemplate jdbcTemplate;

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MMM yyyy");

    private static final DateTimeFormatter SQL_MONTH_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM");

    public DashboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> getDashboardData() {
        return getDashboardData("sixMonths");
    }

    public Map<String, Object> getDashboardData(String period) {

        Map<String, Object> dashboard = new LinkedHashMap<>();

        LocalDate today = LocalDate.now();
        LocalDate startDate;
        LocalDate endDate = today.plusDays(1);

        switch (period) {
            case "all":
                startDate = null;
                endDate = null;
                break;

            case "month":
                startDate = today.withDayOfMonth(1);
                endDate = startDate.plusMonths(1);
                break;

            case "year":
                startDate = today.withDayOfYear(1);
                endDate = startDate.plusYears(1);
                break;

            case "sixMonths":
            default:
                startDate = today.withDayOfMonth(1).minusMonths(5);
                endDate = today.withDayOfMonth(1).plusMonths(1);
                period = "sixMonths";
                break;
        }

        String periodLabel;

        switch (period) {
            case "all":
                periodLabel = "All Time";
                break;
            case "month":
                periodLabel = "This Month";
                break;
            case "year":
                periodLabel = "This Year";
                break;
            default:
                periodLabel = "Last 6 Months";
        }

        dashboard.put("periodLabel", periodLabel);

        // Dashboard Summary

        String incomeDateFilter = period.equals("all")
                ? ""
                : " WHERE income_date >= ? AND income_date < ? ";

        String expenseDateFilter = period.equals("all")
                ? ""
                : " WHERE expense_date >= ? AND expense_date < ? ";

        String summarySql = """
            SELECT
                COALESCE(
                    (SELECT SUM(opening_balance) FROM accounts), 0
                ) AS opening_balance,

                COALESCE(
                    (SELECT SUM(amount) FROM income
                    """ + incomeDateFilter + """
                    ), 0
                ) AS monthly_income,

                COALESCE(
                    (SELECT SUM(amount) FROM expenses
                    """ + expenseDateFilter + """
                    ), 0
                ) AS monthly_expenses,

                (
                    (SELECT COUNT(*) FROM income) +
                    (SELECT COUNT(*) FROM expenses) +
                    (SELECT COUNT(*) FROM transfers)
                ) AS total_transactions,

                (
                    COALESCE((SELECT SUM(opening_balance) FROM accounts), 0) +
                    COALESCE((SELECT SUM(amount) FROM income), 0) -
                    COALESCE((SELECT SUM(amount) FROM expenses), 0)
                ) AS total_balance
            """;

        Map<String, Object> summary;

        if (period.equals("all")) {
            summary = jdbcTemplate.queryForMap(summarySql);
        } else {
            summary = jdbcTemplate.queryForMap(
                    summarySql,
                    startDate,
                    endDate,
                    startDate,
                    endDate
            );
        }

        dashboard.putAll(summary);

        // Financial Health Score

        double selectedIncome =
                ((Number) dashboard.get("monthly_income")).doubleValue();

        double selectedExpenses =
                ((Number) dashboard.get("monthly_expenses")).doubleValue();

        int financialHealthScore;
        String financialHealthLabel;

        if (selectedIncome <= 0) {

            financialHealthScore = 0;
            financialHealthLabel = "Not enough income data";

        } else {

            double savingsRate =
                    (selectedIncome - selectedExpenses) / selectedIncome;

            double calculatedScore = 50 + (savingsRate * 100);

            financialHealthScore = (int) Math.round(
                    Math.max(0, Math.min(100, calculatedScore))
            );

            if (selectedExpenses > selectedIncome) {
                financialHealthLabel = "Expenses exceed income";
            } else if (financialHealthScore >= 80) {
                financialHealthLabel = "Strong financial balance";
            } else if (financialHealthScore >= 60) {
                financialHealthLabel = "Positive financial balance";
            } else {
                financialHealthLabel = "Near break-even";
            }
        }

        dashboard.put("financialHealthScore", financialHealthScore);
        dashboard.put("financialHealthLabel", financialHealthLabel);

        // Monthly Budget Overview - Always current month

        String budgetSummarySql = """
            SELECT
                COALESCE(SUM(b.budget_amount), 0) AS total_budget,

                COALESCE(SUM(COALESCE(e.spent, 0)), 0)
                    AS total_budget_spent

            FROM budgets b

            LEFT JOIN (
                SELECT category, SUM(amount) AS spent
                FROM expenses
                WHERE MONTH(expense_date) = MONTH(CURRENT_DATE())
                AND YEAR(expense_date) = YEAR(CURRENT_DATE())
                GROUP BY category
            ) e ON LOWER(TRIM(b.category)) =
                   LOWER(TRIM(e.category))

            WHERE b.budget_month = MONTH(CURRENT_DATE())
            AND b.budget_year = YEAR(CURRENT_DATE())
            """;

        Map<String, Object> budgetSummary =
                jdbcTemplate.queryForMap(budgetSummarySql);

        double totalBudget =
                ((Number) budgetSummary.get("total_budget")).doubleValue();

        double totalBudgetSpent =
                ((Number) budgetSummary.get("total_budget_spent")).doubleValue();

        double remainingBudget = totalBudget - totalBudgetSpent;

        double budgetUtilization = totalBudget > 0
                ? (totalBudgetSpent / totalBudget) * 100
                : 0;

        dashboard.put("totalBudget", totalBudget);
        dashboard.put("totalBudgetSpent", totalBudgetSpent);
        dashboard.put("remainingBudget", remainingBudget);
        dashboard.put("budgetUtilization",
                Math.round(budgetUtilization * 100.0) / 100.0);

        // Category-wise Budget Overview

        String budgetCategorySql = """
            SELECT
                b.category,
                b.budget_amount,
                COALESCE(e.spent, 0) AS spent,

                b.budget_amount - COALESCE(e.spent, 0)
                    AS remaining,

                CASE
                    WHEN b.budget_amount > 0
                    THEN ROUND(
                        (COALESCE(e.spent, 0) / b.budget_amount) * 100,
                        2
                    )
                    ELSE 0
                END AS utilization

            FROM budgets b

            LEFT JOIN (
                SELECT category, SUM(amount) AS spent
                FROM expenses
                WHERE MONTH(expense_date) = MONTH(CURRENT_DATE())
                AND YEAR(expense_date) = YEAR(CURRENT_DATE())
                GROUP BY category
            ) e ON LOWER(TRIM(b.category)) =
                   LOWER(TRIM(e.category))

            WHERE b.budget_month = MONTH(CURRENT_DATE())
            AND b.budget_year = YEAR(CURRENT_DATE())

            ORDER BY utilization DESC
            """;

        List<Map<String, Object>> budgetCategories =
                jdbcTemplate.queryForList(budgetCategorySql);

        dashboard.put("budgetCategories", budgetCategories);

        // Savings Goals Summary

        String savingsGoalsSummarySql = """
            SELECT
                COUNT(*) AS total_goals,
                COALESCE(SUM(target_amount), 0) AS total_target_amount,
                COALESCE(SUM(saved_amount), 0) AS total_saved_amount,

                COALESCE(
                    SUM(GREATEST(target_amount - saved_amount, 0)), 0
                ) AS total_remaining_amount

            FROM savings_goals
            """;

        Map<String, Object> goalsSummary =
                jdbcTemplate.queryForMap(savingsGoalsSummarySql);

        int totalSavingsGoals =
                ((Number) goalsSummary.get("total_goals")).intValue();

        double totalTargetAmount =
                ((Number) goalsSummary.get("total_target_amount")).doubleValue();

        double totalSavedAmount =
                ((Number) goalsSummary.get("total_saved_amount")).doubleValue();

        double totalRemainingAmount =
                ((Number) goalsSummary.get("total_remaining_amount")).doubleValue();

        double overallSavingsProgress = totalTargetAmount > 0
                ? (totalSavedAmount / totalTargetAmount) * 100
                : 0;

        dashboard.put("totalSavingsGoals", totalSavingsGoals);
        dashboard.put("totalTargetAmount", totalTargetAmount);
        dashboard.put("totalSavedAmount", totalSavedAmount);
        dashboard.put("totalRemainingAmount", totalRemainingAmount);
        dashboard.put("overallSavingsProgress",
                Math.round(overallSavingsProgress * 100.0) / 100.0);

        // Individual Savings Goals

        String savingsGoalsSql = """
            SELECT
                goal_id,
                goal_name,
                target_amount,
                saved_amount,

                GREATEST(target_amount - saved_amount, 0)
                    AS remaining_amount,

                target_date,

                CASE
                    WHEN target_amount > 0
                    THEN ROUND((saved_amount / target_amount) * 100, 2)
                    ELSE 0
                END AS progress,

                CASE
                    WHEN saved_amount >= target_amount
                    THEN 'Completed'
                    ELSE 'In Progress'
                END AS goal_status

            FROM savings_goals

            ORDER BY
                CASE
                    WHEN saved_amount >= target_amount THEN 1
                    ELSE 0
                END,
                target_date ASC
            """;

        dashboard.put(
                "savingsGoals",
                jdbcTemplate.queryForList(savingsGoalsSql)
        );

        // Monthly Savings Trend

        List<Map<String, Object>> trendRows;

        String trendSql = """
            SELECT
                DATE_FORMAT(transaction_month, '%Y-%m') AS month_key,
                SUM(income_amount) AS income,
                SUM(expense_amount) AS expenses

            FROM (
                SELECT
                    DATE_FORMAT(income_date, '%Y-%m-01') AS transaction_month,
                    SUM(amount) AS income_amount,
                    0 AS expense_amount
                FROM income
                """ + incomeDateFilter + """
                GROUP BY DATE_FORMAT(income_date, '%Y-%m-01')

                UNION ALL

                SELECT
                    DATE_FORMAT(expense_date, '%Y-%m-01') AS transaction_month,
                    0 AS income_amount,
                    SUM(amount) AS expense_amount
                FROM expenses
                """ + expenseDateFilter + """
                GROUP BY DATE_FORMAT(expense_date, '%Y-%m-01')
            ) combined_transactions

            GROUP BY transaction_month
            ORDER BY transaction_month ASC
            """;

        if (period.equals("all")) {
            trendRows = jdbcTemplate.queryForList(trendSql);
        } else {
            trendRows = jdbcTemplate.queryForList(
                    trendSql,
                    startDate,
                    endDate,
                    startDate,
                    endDate
            );
        }

        Map<String, Map<String, Object>> trendByMonth = new HashMap<>();

        for (Map<String, Object> row : trendRows) {
            trendByMonth.put(
                    String.valueOf(row.get("month_key")),
                    row
            );
        }

        List<Map<String, Object>> savingsTrend = new ArrayList<>();

        if (!period.equals("all")) {

            YearMonth firstMonth = YearMonth.from(startDate);
            YearMonth lastMonth = YearMonth.from(endDate.minusDays(1));

            for (YearMonth month = firstMonth;
                 !month.isAfter(lastMonth);
                 month = month.plusMonths(1)) {

                String key = month.format(SQL_MONTH_FORMAT);
                Map<String, Object> row = trendByMonth.get(key);

                double income = row == null
                        ? 0
                        : ((Number) row.get("income")).doubleValue();

                double expenses = row == null
                        ? 0
                        : ((Number) row.get("expenses")).doubleValue();

                Map<String, Object> item = new LinkedHashMap<>();

                item.put("month", month.format(MONTH_FORMAT));
                item.put("income", income);
                item.put("expenses", expenses);
                item.put("savings", income - expenses);

                savingsTrend.add(item);
            }

        } else {

            for (Map<String, Object> row : trendRows) {

                String key = String.valueOf(row.get("month_key"));
                YearMonth month = YearMonth.parse(key);

                double income =
                        ((Number) row.get("income")).doubleValue();

                double expenses =
                        ((Number) row.get("expenses")).doubleValue();

                Map<String, Object> item = new LinkedHashMap<>();

                item.put("month", month.format(MONTH_FORMAT));
                item.put("income", income);
                item.put("expenses", expenses);
                item.put("savings", income - expenses);

                savingsTrend.add(item);
            }
        }

        dashboard.put("savingsTrend", savingsTrend);

        // Expense Category Breakdown

        String categorySql = """
            SELECT
                COALESCE(NULLIF(TRIM(category), ''), 'Uncategorized')
                    AS category,
                SUM(amount) AS total

            FROM expenses
            """ + expenseDateFilter + """

            GROUP BY COALESCE(
                NULLIF(TRIM(category), ''),
                'Uncategorized'
            )

            ORDER BY total DESC
            """;

        List<Map<String, Object>> expenseCategories;

        if (period.equals("all")) {
            expenseCategories = jdbcTemplate.queryForList(categorySql);
        } else {
            expenseCategories = jdbcTemplate.queryForList(
                    categorySql,
                    startDate,
                    endDate
            );
        }

        dashboard.put("expenseCategories", expenseCategories);

        // Recent Transactions - Latest 10

        String recentTransactionsSql = """
            SELECT *
            FROM (
                SELECT
                    'Income' AS transaction_type,
                    income_date AS transaction_date,
                    COALESCE(category, source, 'Income') AS category,
                    amount,
                    COALESCE(account, 'N/A') AS account
                FROM income

                UNION ALL

                SELECT
                    'Expense' AS transaction_type,
                    expense_date AS transaction_date,
                    COALESCE(category, 'Uncategorized') AS category,
                    amount,
                    COALESCE(account, 'N/A') AS account
                FROM expenses
            ) AS transactions

            ORDER BY transaction_date DESC
            LIMIT 10
            """;

        dashboard.put(
                "recentTransactions",
                jdbcTemplate.queryForList(recentTransactionsSql)
        );

        return dashboard;
    }
}