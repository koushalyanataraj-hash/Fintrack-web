
package com.fintrack.fintrack_web;

import java.time.YearMonth;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;

@Controller
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    private boolean isLoggedIn(HttpSession session) {
        return session.getAttribute("loggedInUser") != null;
    }

    private int validMonth(Integer month) {
        int value = month == null ? YearMonth.now().getMonthValue() : month;
        return value >= 1 && value <= 12
                ? value : YearMonth.now().getMonthValue();
    }

    private int validYear(Integer year) {
        int value = year == null ? YearMonth.now().getYear() : year;
        return value >= 2000 && value <= 2100
                ? value : YearMonth.now().getYear();
    }

    @GetMapping("/reports")
    public String reports(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            HttpSession session,
            Model model) {

        if (!isLoggedIn(session)) {
            return "redirect:/";
        }

        int selectedMonth = validMonth(month);
        int selectedYear = validYear(year);

        Map<String, Object> reportData =
                reportsService.getReportData(selectedMonth, selectedYear);

        model.addAllAttributes(reportData);
        model.addAttribute("username", session.getAttribute("loggedInUser"));

        return "reports";
    }

    @GetMapping("/reports/export/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            HttpSession session) {

        if (!isLoggedIn(session)) {
            return ResponseEntity.status(401).build();
        }

        int selectedMonth = validMonth(month);
        int selectedYear = validYear(year);

        byte[] file = reportsService
                .createCsv(selectedMonth, selectedYear)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=FinTrack-Report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(file);
    }

    @GetMapping("/reports/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            HttpSession session) throws Exception {

        if (!isLoggedIn(session)) {
            return ResponseEntity.status(401).build();
        }

        int selectedMonth = validMonth(month);
        int selectedYear = validYear(year);

        byte[] file = reportsService.createPdf(
                selectedMonth, selectedYear);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=FinTrack-Report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(file);
    }
}
