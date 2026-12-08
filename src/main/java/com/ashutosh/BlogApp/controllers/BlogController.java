package com.ashutosh.BlogApp.controllers;

import com.ashutosh.BlogApp.dto.BlogRequest;
import com.ashutosh.BlogApp.service.BlogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/blogs")
public class BlogController {

    private final BlogService blogService;

    public BlogController(BlogService blogService) {
        this.blogService = blogService;
    }

    @GetMapping("/dashboard")
    public String showDashboard(Model model, Principal principal) {
        model.addAttribute("username", principal.getName());
        model.addAttribute("blogs", blogService.getBlogsForUser(principal.getName()));
        return "dashboard";
    }

    @GetMapping("/create")
    public String showCreateBlogPage() {
        return "createBlog";
    }

    @PostMapping("/create")
    public String createBlog(@ModelAttribute BlogRequest blogRequest, Principal principal,
                             RedirectAttributes redirectAttributes) {
        blogService.createBlog(blogRequest, principal.getName());
        redirectAttributes.addFlashAttribute("message", "Blog created successfully!");
        return "redirect:/blogs/dashboard";
    }

    @GetMapping("/{id}/edit")
    public String showEditBlogPage(@PathVariable Long id, Model model, Principal principal) {
        model.addAttribute("blog", blogService.getOwnedBlog(id, principal.getName()));
        return "editBlog";
    }

    @PostMapping("/{id}/update")
    public String updateBlog(@PathVariable Long id, @RequestParam String body, Principal principal,
                             RedirectAttributes redirectAttributes) {
        blogService.updateBlog(id, body, principal.getName());
        redirectAttributes.addFlashAttribute("message", "Blog updated.");
        return "redirect:/blogs/dashboard";
    }

    // Deleting changes data, so it is a POST (protected by CSRF), not a GET link.
    @PostMapping("/{id}/delete")
    public String deleteBlog(@PathVariable Long id, Principal principal,
                             RedirectAttributes redirectAttributes) {
        blogService.deleteBlog(id, principal.getName());
        redirectAttributes.addFlashAttribute("message", "Blog deleted.");
        return "redirect:/blogs/dashboard";
    }
}
