
package com.fintrack.fintrack_web;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public String notifications(
            HttpSession session,
            Model model) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        model.addAttribute(
                "notifications",
                notificationService.getAllNotifications(userId));

        model.addAttribute(
                "unreadCount",
                notificationService.getUnreadCount(userId));

        return "notifications";
    }

    @PostMapping("/notifications/read/{id}")
    public String markAsRead(
            @PathVariable int id,
            HttpSession session) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        notificationService.markAsRead(id, userId);

        return "redirect:/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllAsRead(HttpSession session) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        notificationService.markAllAsRead(userId);

        return "redirect:/notifications";
    }

    @PostMapping("/notifications/delete/{id}")
    public String deleteNotification(
            @PathVariable int id,
            HttpSession session) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        notificationService.deleteNotification(id, userId);

        return "redirect:/notifications";
    }

    @PostMapping("/notifications/delete-all")
    public String deleteAllNotifications(HttpSession session) {

        Integer userId = (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        notificationService.deleteAllNotifications(userId);

        return "redirect:/notifications";
    }
}
