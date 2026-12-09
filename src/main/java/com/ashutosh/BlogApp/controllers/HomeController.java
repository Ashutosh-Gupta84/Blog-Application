package com.ashutosh.BlogApp.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    /** The site root opens the Explore feed (or the login page for visitors). */
    @GetMapping("/")
    public String home() {
        return "redirect:/blogs/explore";
    }
}
