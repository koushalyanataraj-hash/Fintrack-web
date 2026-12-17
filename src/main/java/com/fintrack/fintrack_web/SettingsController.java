
package com.fintrack.fintrack_web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping("/settings")
    public String settings(HttpSession session, Model model) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        model.addAttribute("username", settingsService.getUsername(userId));

        return "settings";
    }

    @PostMapping("/settings/update-username")
    public String updateUsername(
            @RequestParam String username,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        username = username.trim();

        if (username.isEmpty() || username.length() > 50) {
            redirectAttributes.addFlashAttribute(
                "error", "Username must contain 1 to 50 characters."
            );
            return "redirect:/settings";
        }

        if (settingsService.usernameExists(username, userId)) {
            redirectAttributes.addFlashAttribute(
                "error", "This username is already taken."
            );
            return "redirect:/settings";
        }

        settingsService.updateUsername(userId, username);

        redirectAttributes.addFlashAttribute(
            "success", "Username updated successfully."
        );

        return "redirect:/settings";
    }

    @PostMapping("/settings/change-password")
    public String changePassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        char[] current = currentPassword.toCharArray();
        char[] updated = newPassword.toCharArray();

        try {
            if (newPassword.length() < 8 || newPassword.length() > 128) {
                redirectAttributes.addFlashAttribute(
                    "error", "New password must contain 8 to 128 characters."
                );
                return "redirect:/settings";
            }

            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute(
                    "error", "New passwords do not match."
                );
                return "redirect:/settings";
            }

            String storedHash = settingsService.getPasswordHash(userId);
            String storedSalt = settingsService.getPasswordSalt(userId);

            if (!PasswordUtil.verifyPassword(current, storedHash, storedSalt)) {
                redirectAttributes.addFlashAttribute(
                    "error", "Current password is incorrect."
                );
                return "redirect:/settings";
            }

            byte[] salt = PasswordUtil.generateSalt();

            String newHash = PasswordUtil.hashPassword(updated, salt);
            String newSalt = PasswordUtil.encodeSalt(salt);

            settingsService.updatePassword(userId, newHash, newSalt);

            redirectAttributes.addFlashAttribute(
                "success", "Password changed successfully."
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                "error", "Unable to change password. Please try again."
            );
        } finally {
            java.util.Arrays.fill(current, '\0');
            java.util.Arrays.fill(updated, '\0');
        }

        return "redirect:/settings";
    }
}
