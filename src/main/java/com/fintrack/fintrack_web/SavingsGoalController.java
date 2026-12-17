
package com.fintrack.fintrack_web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

@Controller
public class SavingsGoalController {

    private final SavingsGoalService savingsGoalService;

    public SavingsGoalController(SavingsGoalService savingsGoalService) {
        this.savingsGoalService = savingsGoalService;
    }

    // Display savings goals
    @GetMapping("/savings-goals")
    public String showGoals(HttpSession session, Model model) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        model.addAttribute("goals", savingsGoalService.getAllGoals());
        model.addAttribute("today", LocalDate.now());

        return "savings-goals";
    }

    // Add savings goal
    @PostMapping("/savings-goals/add")
    public String addGoal(
            @RequestParam String goalName,
            @RequestParam BigDecimal targetAmount,
            @RequestParam(defaultValue = "0") BigDecimal savedAmount,
            @RequestParam(required = false) String targetDate,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        try {
            Date sqlTargetDate = null;

            if (targetDate != null && !targetDate.isBlank()) {
                LocalDate parsedDate = LocalDate.parse(targetDate);

                if (parsedDate.isBefore(LocalDate.now())) {
                    throw new IllegalArgumentException(
                            "Target date cannot be in the past.");
                }

                sqlTargetDate = Date.valueOf(parsedDate);
            }

            savingsGoalService.addGoal(
                    goalName,
                    targetAmount,
                    savedAmount,
                    sqlTargetDate
            );

            redirectAttributes.addFlashAttribute(
                    "success", "Savings goal added successfully!");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/savings-goals";
    }

    // Update saved amount
    @PostMapping("/savings-goals/update")
    public String updateGoal(
            @RequestParam int goalId,
            @RequestParam BigDecimal savedAmount,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        try {
            savingsGoalService.updateSavedAmount(goalId, savedAmount);

            redirectAttributes.addFlashAttribute(
                    "success", "Savings progress updated successfully!");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/savings-goals";
    }

    // Delete savings goal
    @PostMapping("/savings-goals/delete")
    public String deleteGoal(
            @RequestParam int goalId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        try {
            savingsGoalService.deleteGoal(goalId);

            redirectAttributes.addFlashAttribute(
                    "success", "Savings goal deleted successfully!");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "error", "Unable to delete savings goal.");
        }

        return "redirect:/savings-goals";
    }
}
