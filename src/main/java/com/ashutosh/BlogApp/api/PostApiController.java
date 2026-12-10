package com.ashutosh.BlogApp.api;

import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.service.BlogService;
import com.ashutosh.BlogApp.service.CommentService;
import com.ashutosh.BlogApp.service.LikeService;
import com.ashutosh.BlogApp.service.MarkdownService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Read-only JSON API over the same data as the website. Needs a signed-in session or HTTP Basic:
 * curl -u demo:demo12345 http://localhost:8081/api/posts?q=spring
 */
@RestController
@RequestMapping("/api/posts")
public class PostApiController {

    static final int EXCERPT_LENGTH = 200;

    private final BlogService blogs;
    private final CommentService comments;
    private final LikeService likes;
    private final MarkdownService markdown;

    public PostApiController(BlogService blogs, CommentService comments, LikeService likes, MarkdownService markdown) {
        this.blogs = blogs;
        this.comments = comments;
        this.likes = likes;
        this.markdown = markdown;
    }

    public record PostSummary(Long id, String title, String author, LocalDateTime createdAt, String excerpt,
                              long likes, long comments) {
    }

    public record PostPage(List<PostSummary> posts, int page, int size, long totalElements, int totalPages) {
    }

    public record CommentView(String author, String body, LocalDateTime createdAt) {
    }

    public record PostDetail(Long id, String title, String author, LocalDateTime createdAt, String markdown,
                             String html, long likes, List<CommentView> comments) {
    }

    /** Newest first, 9 per page, with the same search as the Explore page. */
    @GetMapping
    public PostPage list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page) {
        Page<Blog> result = blogs.explore(q, page);
        List<Long> ids = result.map(Blog::getId).getContent();
        Map<Long, Long> commentCounts = comments.countFor(ids);
        Map<Long, Long> likeCounts = likes.countFor(ids);
        List<PostSummary> posts = result.getContent().stream()
                .map(b -> new PostSummary(b.getId(), b.getTitle(), b.getUser().getUsername(), b.getCreatedAt(),
                        markdown.excerpt(b.getBody(), EXCERPT_LENGTH),
                        likeCounts.getOrDefault(b.getId(), 0L), commentCounts.getOrDefault(b.getId(), 0L)))
                .toList();
        return new PostPage(posts, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @GetMapping("/{id}")
    public PostDetail get(@PathVariable Long id) {
        Blog b = blogs.getBlog(id);
        List<CommentView> commentViews = comments.getComments(id).stream()
                .map(c -> new CommentView(c.getAuthor().getUsername(), c.getBody(), c.getCreatedAt()))
                .toList();
        return new PostDetail(b.getId(), b.getTitle(), b.getUser().getUsername(), b.getCreatedAt(), b.getBody(),
                markdown.toHtml(b.getBody()), likes.count(id), commentViews);
    }
}
