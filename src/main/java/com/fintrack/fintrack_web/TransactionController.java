
package com.fintrack.fintrack_web;

import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping("/transactions")
    public String showTransactions(
            @RequestParam(defaultValue = "All") String type,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,
            @RequestParam(defaultValue = "") String search,
            HttpSession session,
            Model model) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        if (!type.equals("All")
                && !type.equals("Income")
                && !type.equals("Expense")
                && !type.equals("Transfer")) {
            type = "All";
        }

        if (startDate != null && endDate != null
                && startDate.isAfter(endDate)) {
            model.addAttribute("error",
                    "Start date cannot be after end date.");
            startDate = null;
            endDate = null;
        }

        model.addAttribute(
                "transactions",
                transactionService.getAllTransactions(
                        type, startDate, endDate, search));

        model.addAttribute("selectedType", type);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("search", search);

        return "transactions";
    }
}
