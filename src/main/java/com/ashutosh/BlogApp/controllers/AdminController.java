package com.ashutosh.BlogApp.controllers;

import com.ashutosh.BlogApp.entity.User;
import com.ashutosh.BlogApp.repository.UserRepository;
import com.ashutosh.BlogApp.service.BlogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/** Admin panel: all blogs and users. Only reachable with the ADMIN role (see SecurityConfig). */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final BlogService blogService;
    private final UserRepository userRepository;

    public AdminController(BlogService blogService, UserRepository userRepository) {
        this.blogService = blogService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String adminPanel(Model model) {
        Map<User, Long> users = new LinkedHashMap<>();
        for (User user : userRepository.findAll()) {
            users.put(user, blogService.countBlogsOf(user.getUsername()));
        }
        model.addAttribute("blogs", blogService.getAllBlogs());
        model.addAttribute("users", users);
        return "admin";
    }

    @PostMapping("/blogs/{id}/delete")
    public String deleteBlog(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        blogService.deleteAnyBlog(id);
        redirectAttributes.addFlashAttribute("message", "Blog removed.");
        return "redirect:/admin";
    }
}
