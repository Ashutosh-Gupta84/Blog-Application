package com.ashutosh.BlogApp.controllers;

import com.ashutosh.BlogApp.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/report")
    public String generateReport(Model model, Principal principal) {
        model.addAttribute("report", reportService.getTopFrequentWords(principal.getName()));
        return "report";
    }
}
