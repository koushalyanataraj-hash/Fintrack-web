
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class IncomeController {

    private final IncomeService incomeService;

    public IncomeController(IncomeService incomeService) {
        this.incomeService = incomeService;
    }

    // Display income page
    @GetMapping("/income")
    public String incomePage(
            HttpSession session,
            Model model) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        model.addAttribute(
                "incomeList",
                incomeService.getAllIncome()
        );

        model.addAttribute("income", new Income());

        return "income";
    }

    // Add income
    @PostMapping("/income/add")
    public String addIncome(
            @RequestParam LocalDate incomeDate,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account,
            @RequestParam(required = false) String notes,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        if (incomeDate == null || amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error", "Enter a valid date and amount."
            );

            return "redirect:/income";
        }

        Income income = new Income();

        income.setIncomeDate(incomeDate);
        income.setAmount(amount);
        income.setSource(source);
        income.setCategory(category);
        income.setAccount(account);
        income.setNotes(notes);

        incomeService.addIncome(income);

        redirectAttributes.addFlashAttribute(
                "success", "Income added successfully!"
        );

        return "redirect:/income";
    }

    // Display edit page
    @GetMapping("/income/edit/{id}")
    public String editIncome(
            @PathVariable int id,
            HttpSession session,
            Model model) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        model.addAttribute(
                "income",
                incomeService.getIncomeById(id)
        );

        return "edit-income";
    }

    // Update income
    @PostMapping("/income/update")
    public String updateIncome(
            @RequestParam int incomeId,
            @RequestParam LocalDate incomeDate,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account,
            @RequestParam(required = false) String notes,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        if (incomeDate == null || amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error", "Enter a valid date and amount."
            );

            return "redirect:/income/edit/" + incomeId;
        }

        Income income = new Income();

        income.setIncomeId(incomeId);
        income.setIncomeDate(incomeDate);
        income.setAmount(amount);
        income.setSource(source);
        income.setCategory(category);
        income.setAccount(account);
        income.setNotes(notes);

        incomeService.updateIncome(income);

        redirectAttributes.addFlashAttribute(
                "success", "Income updated successfully!"
        );

        return "redirect:/income";
    }

    // Delete income
    @PostMapping("/income/delete/{id}")
    public String deleteIncome(
            @PathVariable int id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        incomeService.deleteIncome(id);

        redirectAttributes.addFlashAttribute(
                "success", "Income deleted successfully!"
        );

        return "redirect:/income";
    }
}
