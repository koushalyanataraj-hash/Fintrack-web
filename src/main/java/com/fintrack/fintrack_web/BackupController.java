
package com.fintrack.fintrack_web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Controller
public class BackupController {

    private final BackupService backupService;

    public BackupController(BackupService backupService) {
        this.backupService = backupService;
    }

    @GetMapping("/backup")
    public String showBackupPage(Model model) throws Exception {

        List<String> backups = backupService.getBackups()
                .stream()
                .map(path -> path.getFileName().toString())
                .toList();

        model.addAttribute("backups", backups);
        model.addAttribute("backupCount", backups.size());
        model.addAttribute(
                "backupDirectory",
                backupService.getBackupDirectory().toString()
        );

        return "backup";
    }

    @PostMapping("/backup/create")
    public String createBackup(RedirectAttributes redirectAttributes) {

        try {
            Path backup = backupService.createBackup();

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Backup created successfully: "
                            + backup.getFileName()
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Backup failed: " + e.getMessage()
            );
        }

        return "redirect:/backup";
    }

    @PostMapping("/backup/restore")
    public String restoreBackup(
            @RequestParam("backupFile") MultipartFile file,
            @RequestParam(value = "confirmRestore", defaultValue = "false")
            boolean confirmRestore,
            RedirectAttributes redirectAttributes) {

        if (!confirmRestore) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please confirm before restoring."
            );
            return "redirect:/backup";
        }

        if (file == null || file.isEmpty()
                || file.getOriginalFilename() == null
                || !file.getOriginalFilename().toLowerCase().endsWith(".sql")) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please select a valid SQL file."
            );
            return "redirect:/backup";
        }

        Path uploadedFile = null;

        try {
            Files.createDirectories(backupService.getBackupDirectory());

            uploadedFile = Files.createTempFile(
                    backupService.getBackupDirectory(),
                    "restore-upload-",
                    ".sql"
            );

            file.transferTo(uploadedFile);

            backupService.restoreBackup(uploadedFile);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Database restored successfully."
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Restore failed: " + e.getMessage()
            );

        } finally {
            try {
                if (uploadedFile != null) {
                    Files.deleteIfExists(uploadedFile);
                }
            } catch (Exception ignored) {
            }
        }

        return "redirect:/backup";
    }
}
