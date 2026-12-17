
package com.fintrack.fintrack_web;

import java.math.BigDecimal;

import jakarta.servlet.http.HttpSession;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/accounts")
    public String showAccounts(HttpSession session, Model model) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        model.addAttribute("accountList",
                accountService.getAllAccounts());

        return "accounts";
    }

    @PostMapping("/accounts/add")
    public String addAccount(
            @RequestParam String accountName,
            @RequestParam String accountType,
            @RequestParam BigDecimal openingBalance,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        if (accountName.isBlank()
                || accountName.length() > 100
                || accountType.isBlank()
                || accountType.length() > 50
                || openingBalance == null
                || openingBalance.compareTo(BigDecimal.ZERO) < 0
                || openingBalance.scale() > 2
                || openingBalance.precision() > 10) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Please enter valid account details.");

            return "redirect:/accounts";
        }

        Account account = new Account();

        account.setAccountName(accountName.trim());
        account.setAccountType(accountType.trim());
        account.setOpeningBalance(openingBalance);

        try {
            accountService.addAccount(account);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Account added successfully!");

        } catch (DuplicateKeyException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", "An account with this name already exists.");
        }

        return "redirect:/accounts";
    }

    @GetMapping("/accounts/edit/{id}")
    public String editAccount(
            @PathVariable int id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        Account account = accountService.getAccountById(id);

        if (account == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Account not found.");

            return "redirect:/accounts";
        }

        model.addAttribute("account", account);

        return "edit-account";
    }

    @PostMapping("/accounts/update")
    public String updateAccount(
            @RequestParam int accountId,
            @RequestParam String accountName,
            @RequestParam String accountType,
            @RequestParam BigDecimal openingBalance,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        if (accountName.isBlank()
                || accountName.length() > 100
                || accountType.isBlank()
                || accountType.length() > 50
                || openingBalance == null
                || openingBalance.compareTo(BigDecimal.ZERO) < 0
                || openingBalance.scale() > 2
                || openingBalance.precision() > 10) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Please enter valid account details.");

            return "redirect:/accounts/edit/" + accountId;
        }

        Account existing = accountService.getAccountById(accountId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Account not found.");

            return "redirect:/accounts";
        }

        Account account = new Account();

        account.setAccountId(accountId);
        account.setAccountName(accountName.trim());
        account.setAccountType(accountType.trim());
        account.setOpeningBalance(openingBalance);

        try {
            accountService.updateAccount(account);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Account updated successfully!");

        } catch (DuplicateKeyException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", "An account with this name already exists.");
        }

        return "redirect:/accounts";
    }

    @PostMapping("/accounts/delete/{id}")
    public String deleteAccount(
            @PathVariable int id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (session.getAttribute("loggedInUser") == null) {
            return "redirect:/";
        }

        if (accountService.getAccountById(id) == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Account not found.");

            return "redirect:/accounts";
        }

        try {
            accountService.deleteAccount(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Account deleted successfully!");

        } catch (DataIntegrityViolationException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This account is linked to transactions and cannot be deleted.");
        }

        return "redirect:/accounts";
    }
}
