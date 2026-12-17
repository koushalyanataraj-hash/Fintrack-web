
package com.fintrack.fintrack_web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;

@Service
public class SavingsGoalService {

    private final JdbcTemplate jdbcTemplate;

    public SavingsGoalService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Get all savings goals
    public List<SavingsGoal> getAllGoals() {

        String sql = """
                SELECT goal_id, goal_name, target_amount,
                       saved_amount, target_date
                FROM savings_goals
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            SavingsGoal goal = new SavingsGoal();

            goal.setGoalId(rs.getInt("goal_id"));
            goal.setGoalName(rs.getString("goal_name"));
            goal.setTargetAmount(rs.getBigDecimal("target_amount"));
            goal.setSavedAmount(rs.getBigDecimal("saved_amount"));

            Date targetDate = rs.getDate("target_date");

            if (targetDate != null) {
                goal.setTargetDate(targetDate.toLocalDate());
            }

            return goal;
        });
    }

    // Add a new savings goal
    public void addGoal(
            String goalName,
            BigDecimal targetAmount,
            BigDecimal savedAmount,
            Date targetDate) {

        if (goalName == null || goalName.isBlank()) {
            throw new IllegalArgumentException("Goal name is required.");
        }

        if (targetAmount == null ||
                targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Target amount must be greater than zero.");
        }

        if (savedAmount == null ||
                savedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Saved amount cannot be negative.");
        }

        if (savedAmount.compareTo(targetAmount) > 0) {
            throw new IllegalArgumentException(
                    "Saved amount cannot exceed target amount.");
        }

        if (goalName.length() > 100) {
            throw new IllegalArgumentException(
                    "Goal name must not exceed 100 characters.");
        }

        String sql = """
                INSERT INTO savings_goals
                (goal_name, target_amount, saved_amount, target_date)
                VALUES (?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                goalName.trim(),
                targetAmount,
                savedAmount,
                targetDate
        );
    }

    // Update saved amount
    public void updateSavedAmount(int goalId, BigDecimal savedAmount) {

        if (savedAmount == null ||
                savedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Saved amount cannot be negative.");
        }

        String checkSql = """
                SELECT target_amount
                FROM savings_goals
                WHERE goal_id = ?
                """;

        BigDecimal targetAmount = jdbcTemplate.queryForObject(
                checkSql,
                BigDecimal.class,
                goalId
        );

        if (savedAmount.compareTo(targetAmount) > 0) {
            throw new IllegalArgumentException(
                    "Saved amount cannot exceed target amount.");
        }

        String sql = """
                UPDATE savings_goals
                SET saved_amount = ?
                WHERE goal_id = ?
                """;

        jdbcTemplate.update(sql, savedAmount, goalId);
    }

    // Delete a savings goal
    public void deleteGoal(int goalId) {

        String sql = """
                DELETE FROM savings_goals
                WHERE goal_id = ?
                """;

        jdbcTemplate.update(sql, goalId);
    }
}
