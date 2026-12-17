
package com.fintrack.fintrack_web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;
    private final SettingsService settingsService;
    private final NotificationService notificationService;

    public DashboardController(
            DashboardService dashboardService,
            SettingsService settingsService,
            NotificationService notificationService) {

        this.dashboardService = dashboardService;
        this.settingsService = settingsService;
        this.notificationService = notificationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(
            HttpSession session,
            Model model,
            @RequestParam(defaultValue = "sixMonths") String period) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        if (!period.equals("all")
                && !period.equals("month")
                && !period.equals("sixMonths")
                && !period.equals("year")) {
            period = "sixMonths";
        }

        String username = settingsService.getUsername(userId);

        model.addAttribute("username", username);
        model.addAttribute("selectedPeriod", period);

        model.addAttribute(
                "dashboard",
                dashboardService.getDashboardData(period)
        );

        model.addAttribute(
                "unreadCount",
                notificationService.getUnreadCount(userId)
        );

        return "dashboard";
    }
}