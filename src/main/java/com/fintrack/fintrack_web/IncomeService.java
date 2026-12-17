
package com.fintrack.fintrack_web;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class IncomeService {

    private final JdbcTemplate jdbcTemplate;

    public IncomeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Get all income records
    public List<Income> getAllIncome() {

        String sql = """
            SELECT income_id, income_date, amount,
                   source, category, account, notes
            FROM income
            ORDER BY income_date DESC, income_id DESC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Income income = new Income();

            income.setIncomeId(rs.getInt("income_id"));
            income.setIncomeDate(
                    rs.getDate("income_date").toLocalDate()
            );
            income.setAmount(rs.getBigDecimal("amount"));
            income.setSource(rs.getString("source"));
            income.setCategory(rs.getString("category"));
            income.setAccount(rs.getString("account"));
            income.setNotes(rs.getString("notes"));

            return income;
        });
    }

    // Add income
    public void addIncome(Income income) {

        String sql = """
            INSERT INTO income
            (income_date, amount, source, category, account, notes)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(
                sql,
                income.getIncomeDate(),
                income.getAmount(),
                income.getSource(),
                income.getCategory(),
                income.getAccount(),
                income.getNotes()
        );
    }

    // Get income by ID
    public Income getIncomeById(int id) {

        String sql = """
            SELECT income_id, income_date, amount,
                   source, category, account, notes
            FROM income
            WHERE income_id = ?
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {

            Income income = new Income();

            income.setIncomeId(rs.getInt("income_id"));
            income.setIncomeDate(
                    rs.getDate("income_date").toLocalDate()
            );
            income.setAmount(rs.getBigDecimal("amount"));
            income.setSource(rs.getString("source"));
            income.setCategory(rs.getString("category"));
            income.setAccount(rs.getString("account"));
            income.setNotes(rs.getString("notes"));

            return income;

        }, id);
    }

    // Update income
    public void updateIncome(Income income) {

        String sql = """
            UPDATE income
            SET income_date = ?,
                amount = ?,
                source = ?,
                category = ?,
                account = ?,
                notes = ?
            WHERE income_id = ?
            """;

        jdbcTemplate.update(
                sql,
                income.getIncomeDate(),
                income.getAmount(),
                income.getSource(),
                income.getCategory(),
                income.getAccount(),
                income.getNotes(),
                income.getIncomeId()
        );
    }

    // Delete income
    public void deleteIncome(int id) {

        String sql = "DELETE FROM income WHERE income_id = ?";

        jdbcTemplate.update(sql, id);
    }
}
