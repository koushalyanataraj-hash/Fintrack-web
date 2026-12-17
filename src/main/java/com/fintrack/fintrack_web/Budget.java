
package com.fintrack.fintrack_web;

import java.math.BigDecimal;

public class Budget {

    private int budgetId;
    private String category;
    private BigDecimal budgetAmount;
    private int budgetMonth;
    private int budgetYear;
    private BigDecimal spentAmount = BigDecimal.ZERO;

    public int getBudgetId() { return budgetId; }
    public void setBudgetId(int budgetId) { this.budgetId = budgetId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getBudgetAmount() { return budgetAmount; }
    public void setBudgetAmount(BigDecimal budgetAmount) {
        this.budgetAmount = budgetAmount;
    }

    public int getBudgetMonth() { return budgetMonth; }
    public void setBudgetMonth(int budgetMonth) {
        this.budgetMonth = budgetMonth;
    }

    public int getBudgetYear() { return budgetYear; }
    public void setBudgetYear(int budgetYear) {
        this.budgetYear = budgetYear;
    }

    public BigDecimal getSpentAmount() { return spentAmount; }
    public void setSpentAmount(BigDecimal spentAmount) {
        this.spentAmount = spentAmount;
    }

    public BigDecimal getRemainingAmount() {
        return budgetAmount.subtract(spentAmount);
    }
}
