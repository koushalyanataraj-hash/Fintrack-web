
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    // Display expenses
    @GetMapping("/expenses")
    public String showExpenses(HttpSession session, Model model) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        model.addAttribute(
                "expenseList",
                expenseService.getAllExpenses(userId)
        );

        model.addAttribute("expense", new Expense());

        return "expense";
    }

    // Add expense
    @PostMapping("/expenses/add")
    public String addExpense(
            @RequestParam LocalDate expenseDate,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String merchant,
            @RequestParam(required = false) String paymentMethod,
            @RequestParam(required = false) String account,
            @RequestParam(required = false) String notes,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        if (expenseDate == null || amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please enter a valid date and amount."
            );

            return "redirect:/expenses";
        }

        Expense expense = new Expense();

        expense.setExpenseDate(expenseDate);
        expense.setAmount(amount);
        expense.setCategory(category);
        expense.setMerchant(merchant);
        expense.setPaymentMethod(paymentMethod);
        expense.setAccount(account);
        expense.setNotes(notes);

        expenseService.addExpense(expense, userId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Expense added successfully!"
        );

        return "redirect:/expenses";
    }

    // Open edit page
    @GetMapping("/expenses/edit/{id}")
    public String editExpense(
            @PathVariable int id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        Expense expense = expenseService.getExpenseById(id, userId);

        if (expense == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Expense record not found."
            );

            return "redirect:/expenses";
        }

        model.addAttribute("expense", expense);

        return "edit-expense";
    }

    // Update expense
    @PostMapping("/expenses/update")
    public String updateExpense(
            @RequestParam int expenseId,
            @RequestParam LocalDate expenseDate,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String merchant,
            @RequestParam(required = false) String paymentMethod,
            @RequestParam(required = false) String account,
            @RequestParam(required = false) String notes,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        if (expenseDate == null || amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please enter a valid date and amount."
            );

            return "redirect:/expenses/edit/" + expenseId;
        }

        Expense expense = new Expense();

        expense.setExpenseId(expenseId);
        expense.setExpenseDate(expenseDate);
        expense.setAmount(amount);
        expense.setCategory(category);
        expense.setMerchant(merchant);
        expense.setPaymentMethod(paymentMethod);
        expense.setAccount(account);
        expense.setNotes(notes);

        try {
            expenseService.updateExpense(expense, userId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Expense updated successfully!"
            );

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/expenses";
        }

        return "redirect:/expenses";
    }

    // Delete expense
    @PostMapping("/expenses/delete/{id}")
    public String deleteExpense(
            @PathVariable int id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        expenseService.deleteExpense(id, userId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Expense deleted successfully!"
        );

        return "redirect:/expenses";
    }
}
