
package com.fintrack.fintrack_web;

import java.util.Arrays;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private final AuthenticationService authenticationService;

    public HomeController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @GetMapping("/")
    public String home() {
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        char[] passwordChars = password.toCharArray();

        try {
            Integer userId = authenticationService.authenticate(
                    username.trim(),
                    passwordChars
            );

            if (userId != null) {
                session.setAttribute("loggedInUser", userId);

                return "redirect:/dashboard";
            }

            model.addAttribute(
                    "error",
                    "Invalid username or password!"
            );

            return "login";

        } catch (Exception e) {

            model.addAttribute(
                    "error",
                    "Unable to login. Please try again."
            );

            return "login";

        } finally {
            Arrays.fill(passwordChars, '\0');
        }
    }
}
