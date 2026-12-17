
package com.fintrack.fintrack_web;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @GetMapping("/transfers")
    public String showTransfers(HttpSession session, Model model) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        model.addAttribute(
            "transfers",
            transferService.getAllTransfers()
        );

        model.addAttribute(
            "accounts",
            transferService.getAllAccounts()
        );

        return "transfers";
    }

    @PostMapping("/transfers/add")
    public String addTransfer(
            @RequestParam LocalDate transferDate,
            @RequestParam String fromAccount,
            @RequestParam String toAccount,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String notes,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        try {
            if (transferDate.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                    "Transfer date cannot be in the future."
                );
            }

            if (fromAccount == null || toAccount == null ||
                !transferService.getAllAccounts().contains(fromAccount) ||
                !transferService.getAllAccounts().contains(toAccount)) {
                throw new IllegalArgumentException(
                    "Please select valid accounts."
                );
            }

            transferService.addTransfer(
                transferDate,
                fromAccount,
                toAccount,
                amount,
                notes
            );

            redirectAttributes.addFlashAttribute(
                "success",
                "Transfer added successfully!"
            );

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                "error",
                e.getMessage()
            );
        }

        return "redirect:/transfers";
    }
}
