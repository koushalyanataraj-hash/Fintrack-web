
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping("/budgets")
    public String showBudgets(
            HttpSession session,
            Model model) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        model.addAttribute(
            "budgets",
            budgetService.getAllBudgets(userId)
        );

        model.addAttribute(
            "currentMonth",
            LocalDate.now().getMonthValue()
        );

        model.addAttribute(
            "currentYear",
            Year.now().getValue()
        );

        return "budgets";
    }

    @PostMapping("/budgets/add")
    public String addBudget(
            @RequestParam String category,
            @RequestParam BigDecimal budgetAmount,
            @RequestParam int budgetMonth,
            @RequestParam int budgetYear,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        try {

            budgetService.addBudget(
                userId,
                category,
                budgetAmount,
                budgetMonth,
                budgetYear
            );

            redirectAttributes.addFlashAttribute(
                "success",
                "Budget added successfully!"
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                "error",
                e.getMessage()
            );
        }

        return "redirect:/budgets";
    }

    @PostMapping("/budgets/delete")
    public String deleteBudget(
            @RequestParam int budgetId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        budgetService.deleteBudget(budgetId, userId);

        redirectAttributes.addFlashAttribute(
            "success",
            "Budget deleted successfully!"
        );

        return "redirect:/budgets";
    }
}
