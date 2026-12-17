
package com.fintrack.fintrack_web;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ReportsService {

    private final JdbcTemplate jdbcTemplate;

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    public ReportsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private BigDecimal getTotal(String sql, Object... args) {
        BigDecimal result = jdbcTemplate.queryForObject(
                sql, BigDecimal.class, args);

        return result == null ? ZERO : result;
    }

    private Date sqlDate(YearMonth month) {
        return Date.valueOf(month.atDay(1));
    }

    private BigDecimal getIncome(YearMonth month) {
        return getTotal(
                "SELECT COALESCE(SUM(amount), 0) FROM income " +
                "WHERE income_date >= ? AND income_date < ?",
                sqlDate(month), sqlDate(month.plusMonths(1)));
    }

    private BigDecimal getExpenses(YearMonth month) {
        return getTotal(
                "SELECT COALESCE(SUM(amount), 0) FROM expenses " +
                "WHERE expense_date >= ? AND expense_date < ?",
                sqlDate(month), sqlDate(month.plusMonths(1)));
    }

    private double percentageChange(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(ZERO) == 0) {
            return current.compareTo(ZERO) == 0 ? 0 : 100;
        }

        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public Map<String, Object> getReportData(int month, int year) {

        YearMonth selectedMonth = YearMonth.of(year, month);
        YearMonth previousMonth = selectedMonth.minusMonths(1);

        BigDecimal totalIncome = getIncome(selectedMonth);
        BigDecimal totalExpenses = getExpenses(selectedMonth);
        BigDecimal totalSavings = totalIncome.subtract(totalExpenses);

        BigDecimal previousIncome = getIncome(previousMonth);
        BigDecimal previousExpenses = getExpenses(previousMonth);

        List<Map<String, Object>> categories = jdbcTemplate.query(
                "SELECT COALESCE(category, 'Uncategorized') AS category, " +
                "SUM(amount) AS amount FROM expenses " +
                "WHERE expense_date >= ? AND expense_date < ? " +
                "GROUP BY category ORDER BY amount DESC",
                (rs, rowNum) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("category", rs.getString("category"));
                    row.put("amount", rs.getBigDecimal("amount"));
                    return row;
                },
                sqlDate(selectedMonth),
                sqlDate(selectedMonth.plusMonths(1))
        );

        List<String> monthlyLabels = new ArrayList<>();
        List<BigDecimal> monthlyIncome = new ArrayList<>();
        List<BigDecimal> monthlyExpenses = new ArrayList<>();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yyyy");

        for (int i = 5; i >= 0; i--) {
            YearMonth current = selectedMonth.minusMonths(i);

            monthlyLabels.add(current.format(formatter));
            monthlyIncome.add(getIncome(current));
            monthlyExpenses.add(getExpenses(current));
        }

        List<String> categoryLabels = new ArrayList<>();
        List<BigDecimal> categoryAmounts = new ArrayList<>();

        for (Map<String, Object> category : categories) {
            categoryLabels.add((String) category.get("category"));
            categoryAmounts.add((BigDecimal) category.get("amount"));
        }

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("monthName", selectedMonth.format(
                DateTimeFormatter.ofPattern("MMMM yyyy")));

        data.put("totalIncome", totalIncome);
        data.put("totalExpenses", totalExpenses);
        data.put("totalSavings", totalSavings);

        data.put("previousIncome", previousIncome);
        data.put("previousExpenses", previousExpenses);

        data.put("incomeChange",
                percentageChange(totalIncome, previousIncome));

        data.put("expenseChange",
                percentageChange(totalExpenses, previousExpenses));

        data.put("categories", categories);

        data.put("monthlyLabels", monthlyLabels);
        data.put("monthlyIncome", monthlyIncome);
        data.put("monthlyExpenses", monthlyExpenses);

        data.put("categoryLabels", categoryLabels);
        data.put("categoryAmounts", categoryAmounts);

        data.put("selectedMonth", month);
        data.put("selectedYear", year);

        return data;
    }

    public String createCsv(int month, int year) {

        Map<String, Object> data = getReportData(month, year);

        StringBuilder csv = new StringBuilder();

        csv.append("FINTRACK - FINANCIAL REPORT\n");
        csv.append("Month,").append(csvValue(data.get("monthName"))).append("\n\n");

        csv.append("Financial Summary\n");
        csv.append("Type,Amount\n");
        csv.append("Total Income,").append(data.get("totalIncome")).append("\n");
        csv.append("Total Expenses,").append(data.get("totalExpenses")).append("\n");
        csv.append("Net Savings,").append(data.get("totalSavings")).append("\n\n");

        csv.append("Expense Category Breakdown\n");
        csv.append("Category,Amount\n");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> categories =
                (List<Map<String, Object>>) data.get("categories");

        for (Map<String, Object> category : categories) {
            csv.append(csvValue(category.get("category")))
               .append(",")
               .append(category.get("amount"))
               .append("\n");
        }

        csv.append("\nPrevious Month Comparison\n");
        csv.append("Type,Current Month,Previous Month,Change Percentage\n");

        csv.append("Income,")
           .append(data.get("totalIncome")).append(",")
           .append(data.get("previousIncome")).append(",")
           .append(data.get("incomeChange")).append("%\n");

        csv.append("Expenses,")
           .append(data.get("totalExpenses")).append(",")
           .append(data.get("previousExpenses")).append(",")
           .append(data.get("expenseChange")).append("%\n");

        return csv.toString();
    }

    private String csvValue(Object value) {
        String text = value == null ? "" : value.toString();

        if (text.startsWith("=") || text.startsWith("+")
                || text.startsWith("-") || text.startsWith("@")) {
            text = "'" + text;
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    public byte[] createPdf(int month, int year) throws Exception {

        Map<String, Object> data = getReportData(month, year);

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Document document = new Document();

        PdfWriter.getInstance(document, output);

        document.open();

        Font titleFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 20);

        Font headingFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 14);

        document.add(new Paragraph("FinTrack - Financial Report", titleFont));
        document.add(new Paragraph("Month: " + data.get("monthName")));
        document.add(new Paragraph(" "));

        document.add(new Paragraph("Financial Summary", headingFont));

        PdfPTable summary = new PdfPTable(2);
        summary.setWidthPercentage(100);

        summary.addCell(new Phrase("Type"));
        summary.addCell(new Phrase("Amount"));

        summary.addCell("Total Income");
        summary.addCell(data.get("totalIncome").toString());

        summary.addCell("Total Expenses");
        summary.addCell(data.get("totalExpenses").toString());

        summary.addCell("Net Savings");
        summary.addCell(data.get("totalSavings").toString());

        document.add(summary);
        document.add(new Paragraph(" "));

        document.add(new Paragraph("Expense Category Breakdown", headingFont));

        PdfPTable categoryTable = new PdfPTable(2);
        categoryTable.setWidthPercentage(100);

        categoryTable.addCell("Category");
        categoryTable.addCell("Amount");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> categories =
                (List<Map<String, Object>>) data.get("categories");

        if (categories.isEmpty()) {
            categoryTable.addCell("No expenses recorded");
            categoryTable.addCell("0.00");
        } else {
            for (Map<String, Object> category : categories) {
                categoryTable.addCell(
                        String.valueOf(category.get("category")));

                categoryTable.addCell(
                        String.valueOf(category.get("amount")));
            }
        }

        document.add(categoryTable);
        document.add(new Paragraph(" "));

        document.add(new Paragraph("Previous Month Comparison", headingFont));

        PdfPTable comparison = new PdfPTable(4);
        comparison.setWidthPercentage(100);

        comparison.addCell("Type");
        comparison.addCell("Current");
        comparison.addCell("Previous");
        comparison.addCell("Change");

        comparison.addCell("Income");
        comparison.addCell(data.get("totalIncome").toString());
        comparison.addCell(data.get("previousIncome").toString());
        comparison.addCell(data.get("incomeChange") + "%");

        comparison.addCell("Expenses");
        comparison.addCell(data.get("totalExpenses").toString());
        comparison.addCell(data.get("previousExpenses").toString());
        comparison.addCell(data.get("expenseChange") + "%");

        document.add(comparison);

        document.add(new Paragraph(" "));
        document.add(new Paragraph("Generated by FinTrack Personal Finance System"));

        document.close();

        return output.toByteArray();
    }
}
