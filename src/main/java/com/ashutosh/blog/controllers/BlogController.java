package com.ashutosh.blog.controllers;

import com.ashutosh.blog.dto.BlogBodyForm;
import com.ashutosh.blog.dto.BlogRequest;
import com.ashutosh.blog.dto.CommentForm;
import com.ashutosh.blog.entity.Blog;
import com.ashutosh.blog.service.BlogService;
import com.ashutosh.blog.service.CommentService;
import com.ashutosh.blog.service.LikeService;
import com.ashutosh.blog.service.MarkdownService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/blogs")
public class BlogController {

    private static final Logger log = LoggerFactory.getLogger(BlogController.class);

    static final int CARD_EXCERPT = 180;

    private final BlogService blogService;
    private final CommentService commentService;
    private final LikeService likeService;
    private final MarkdownService markdown;

    public BlogController(BlogService blogService, CommentService commentService, LikeService likeService,
                          MarkdownService markdown) {
        this.blogService = blogService;
        this.commentService = commentService;
        this.likeService = likeService;
        this.markdown = markdown;
    }

    @GetMapping("/explore")
    public String explore(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                          Model model) {
        Page<Blog> blogs = blogService.explore(q, page);
        model.addAttribute("blogs", blogs);
        model.addAttribute("q", q.trim());
        List<Long> ids = blogs.map(Blog::getId).getContent();
        model.addAttribute("commentCounts", commentService.countFor(ids));
        model.addAttribute("likeCounts", likeService.countFor(ids));
        Map<Long, String> excerpts = new HashMap<>();
        blogs.forEach(b -> excerpts.put(b.getId(), markdown.excerpt(b.getBody(), CARD_EXCERPT)));
        model.addAttribute("excerpts", excerpts);
        return "explore";
    }

    @GetMapping("/{id}")
    public String viewBlog(@PathVariable Long id, Model model, Principal principal) {
        Blog blog = blogService.getBlog(id);
        model.addAttribute("blog", blog);
        model.addAttribute("bodyHtml", markdown.toHtml(blog.getBody()));
        model.addAttribute("comments", commentService.getComments(id));
        model.addAttribute("likeCount", likeService.count(id));
        model.addAttribute("liked", likeService.likedBy(id, principal.getName()));
        model.addAttribute("username", principal.getName());
        return "blog";
    }

    // Like or unlike. A POST, so it's protected by CSRF like every other change.
    @PostMapping("/{id}/like")
    public String toggleLike(@PathVariable Long id, Principal principal) {
        likeService.toggle(id, principal.getName());
        return "redirect:/blogs/" + id + "#like";
    }

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable Long id, @Valid @ModelAttribute CommentForm commentForm, BindingResult result,
                             Principal principal, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            // Back to the post with the message and the text kept, instead of an error page.
            redirectAttributes.addFlashAttribute("commentError", result.getFieldError("body").getDefaultMessage());
            redirectAttributes.addFlashAttribute("commentDraft", commentForm.getBody());
            return "redirect:/blogs/" + id + "#comments";
        }
        commentService.addComment(id, commentForm.getBody(), principal.getName());
        log.info("comment.added blog={} user={}", id, principal.getName());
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
    public String showCreateBlogPage(Model model) {
        model.addAttribute("blogRequest", new BlogRequest());
        return "createBlog";
    }

    @PostMapping("/create")
    public String createBlog(@Valid @ModelAttribute BlogRequest blogRequest, BindingResult result, Principal principal,
                             RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "createBlog";
        }
        Blog created = blogService.createBlog(blogRequest, principal.getName());
        log.info("blog.created id={} user={}", created.getId(), principal.getName());
        redirectAttributes.addFlashAttribute("message", "Blog created successfully!");
        return "redirect:/blogs/dashboard";
    }

    @GetMapping("/{id}/edit")
    public String showEditBlogPage(@PathVariable Long id, Model model, Principal principal) {
        model.addAttribute("blog", blogService.getOwnedBlog(id, principal.getName()));
        return "editBlog";
    }

    @PostMapping("/{id}/update")
    public String updateBlog(@PathVariable Long id, @Valid @ModelAttribute BlogBodyForm form, BindingResult result,
                             Principal principal, Model model, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("blog", blogService.getOwnedBlog(id, principal.getName()));
            model.addAttribute("draft", form.getBody());
            model.addAttribute("bodyError", result.getFieldError("body").getDefaultMessage());
            return "editBlog";
        }
        blogService.updateBlog(id, form.getBody(), principal.getName());
        log.info("blog.updated id={} user={}", id, principal.getName());
        redirectAttributes.addFlashAttribute("message", "Blog updated.");
        return "redirect:/blogs/dashboard";
    }

    // Deleting changes data, so it is a POST (protected by CSRF), not a GET link.
    @PostMapping("/{id}/delete")
    public String deleteBlog(@PathVariable Long id, Principal principal,
                             RedirectAttributes redirectAttributes) {
        blogService.deleteBlog(id, principal.getName());
        log.info("blog.deleted id={} user={}", id, principal.getName());
        redirectAttributes.addFlashAttribute("message", "Blog deleted.");
        return "redirect:/blogs/dashboard";
    }
}
