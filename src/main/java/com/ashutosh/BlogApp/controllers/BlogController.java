package com.ashutosh.BlogApp.controllers;

import com.ashutosh.BlogApp.dto.BlogRequest;
import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.service.BlogService;
import com.ashutosh.BlogApp.service.CommentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/blogs")
public class BlogController {

    private final BlogService blogService;
    private final CommentService commentService;

    public BlogController(BlogService blogService, CommentService commentService) {
        this.blogService = blogService;
        this.commentService = commentService;
    }

    @GetMapping("/explore")
    public String explore(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                          Model model) {
        Page<Blog> blogs = blogService.explore(q, page);
        model.addAttribute("blogs", blogs);
        model.addAttribute("q", q.trim());
        model.addAttribute("commentCounts", commentService.countFor(blogs.map(Blog::getId).getContent()));
        return "explore";
    }

    @GetMapping("/{id}")
    public String viewBlog(@PathVariable Long id, Model model, Principal principal) {
        model.addAttribute("blog", blogService.getBlog(id));
        model.addAttribute("comments", commentService.getComments(id));
        model.addAttribute("username", principal.getName());
        return "blog";
    }

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable Long id, @RequestParam String body, Principal principal,
                             RedirectAttributes redirectAttributes) {
        commentService.addComment(id, body, principal.getName());
        redirectAttributes.addFlashAttribute("message", "Comment posted.");
        return "redirect:/blogs/" + id + "#comments";
    }

    @PostMapping("/{id}/comments/{commentId}/delete")
    public String deleteComment(@PathVariable Long id, @PathVariable Long commentId, Principal principal,
                                HttpServletRequest request, RedirectAttributes redirectAttributes) {
        commentService.deleteComment(id, commentId, principal.getName(), request.isUserInRole("ADMIN"));
        redirectAttributes.addFlashAttribute("message", "Comment deleted.");
        return "redirect:/blogs/" + id + "#comments";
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
