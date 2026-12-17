
package com.fintrack.fintrack_web;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RecurringTransactionController {

    private final RecurringTransactionService recurringService;
    private final RecurringTransactionProcessor processor;

    public RecurringTransactionController(
            RecurringTransactionService recurringService,
            RecurringTransactionProcessor processor) {

        this.recurringService = recurringService;
        this.processor = processor;
    }

    @GetMapping("/recurring")
    public String recurringTransactions(
            HttpSession session, Model model) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        model.addAttribute(
                "transactions",
                recurringService.getAllTransactions()
        );

        model.addAttribute(
                "totalActiveAmount",
                recurringService.getTotalActiveAmount()
        );

        model.addAttribute(
                "newTransaction",
                new RecurringTransaction()
        );

        return "recurring";
    }

    @PostMapping("/recurring/add")
    public String addTransaction(
            @ModelAttribute("newTransaction")
            RecurringTransaction transaction,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        try {
            if (transaction.getAmount() == null
                    || transaction.getAmount().signum() <= 0
                    || transaction.getNextDueDate() == null
                    || transaction.getTransactionType() == null
                    || transaction.getFrequency() == null) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Please enter valid transaction details."
                );

                return "redirect:/recurring";
            }

            recurringService.addTransaction(transaction);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Recurring transaction added successfully!"
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to add recurring transaction."
            );
        }

        return "redirect:/recurring";
    }

    @PostMapping("/recurring/toggle")
    public String toggleStatus(
            @RequestParam int recurringId,
            @RequestParam boolean active,
            HttpSession session) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        recurringService.updateStatus(recurringId, active);

        return "redirect:/recurring";
    }

    @PostMapping("/recurring/delete")
    public String deleteTransaction(
            @RequestParam int recurringId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        recurringService.deleteTransaction(recurringId);

        redirectAttributes.addFlashAttribute(
                "success",
                "Recurring transaction deleted."
        );

        return "redirect:/recurring";
    }

    @PostMapping("/recurring/process")
    public String processDueTransactions(
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        try {
            int count = processor.processDueTransactions();

            redirectAttributes.addFlashAttribute(
                    "success",
                    count + " recurring transaction(s) processed successfully!"
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to process recurring transactions: "
                            + e.getMessage()
            );
        }

        return "redirect:/recurring";
    }
}
