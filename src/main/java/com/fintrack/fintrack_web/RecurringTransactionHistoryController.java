
package com.fintrack.fintrack_web;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RecurringTransactionHistoryController {

    private final RecurringTransactionHistoryService historyService;

    public RecurringTransactionHistoryController(
            RecurringTransactionHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/recurring-history")
    public String recurringHistory(
            HttpSession session,
            Model model,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        Integer userId =
                (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/";
        }

        List<RecurringTransactionHistory> history =
                historyService.getFilteredHistory(
                        search, type, fromDate, toDate
                );

        model.addAttribute("history", history);
        model.addAttribute("search", search);
        model.addAttribute("selectedType",
                type == null ? "All" : type);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);

        return "recurring-history";
    }

    @GetMapping("/recurring-history/export")
    public ResponseEntity<byte[]> exportHistory(
            HttpSession session,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        Integer userId =
                (Integer) session.getAttribute("loggedInUser");

        if (userId == null) {
            return ResponseEntity.status(401).build();
        }

        List<RecurringTransactionHistory> history =
                historyService.getFilteredHistory(
                        search, type, fromDate, toDate
                );

        StringBuilder csv = new StringBuilder();

        // UTF-8 BOM for spreadsheet compatibility
        csv.append('\uFEFF');

        csv.append("History ID,Recurring ID,Type,Description,Amount,")
           .append("Category,Account,Transaction Date,Notes\n");

        for (RecurringTransactionHistory item : history) {

            csv.append(item.getHistoryId()).append(",");
            csv.append(item.getRecurringId() == null
                    ? "" : item.getRecurringId()).append(",");
            csv.append(csvValue(item.getTransactionType())).append(",");
            csv.append(csvValue(item.getDescription())).append(",");
            csv.append(item.getAmount()).append(",");
            csv.append(csvValue(item.getCategory())).append(",");
            csv.append(csvValue(item.getAccount())).append(",");
            csv.append(item.getTransactionDate() == null
                    ? "" : item.getTransactionDate()).append(",");
            csv.append(csvValue(item.getNotes())).append("\n");
        }

        byte[] file = csv.toString()
                .getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=recurring_transaction_history.csv"
                )
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(file.length)
                .body(file);
    }

    private String csvValue(String value) {

        if (value == null) {
            return "\"\"";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
