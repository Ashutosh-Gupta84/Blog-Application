package com.ashutosh.BlogApp.config;

import com.ashutosh.BlogApp.dto.BlogRequest;
import com.ashutosh.BlogApp.repository.BlogRepository;
import com.ashutosh.BlogApp.service.AuthService;
import com.ashutosh.BlogApp.service.BlogService;
import com.ashutosh.BlogApp.service.CommentService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Fills the in-memory database with sample users, blogs and comments when running with the "demo" profile.
 * Demo logins: demo / demo12345 (writer) and admin / admin12345 (admin).
 */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private final AuthService auth;
    private final BlogService blogs;
    private final CommentService comments;
    private final BlogRepository blogRepository;

    public DemoDataLoader(AuthService auth, BlogService blogs, CommentService comments, BlogRepository blogRepository) {
        this.auth = auth;
        this.blogs = blogs;
        this.comments = comments;
        this.blogRepository = blogRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        auth.registerUser("demo", "demo12345", "demo12345");
        auth.registerUser("admin", "admin12345", "admin12345");
        auth.registerUser("priya", "priya-pass", "priya-pass");
        auth.registerUser("rahul", "rahul-pass", "rahul-pass");

        post("priya", "Why I switched to constructor injection",
                "Field injection looks short, but it hides dependencies and makes classes hard to test.\n\n"
                + "With constructor injection every dependency is visible, the object is always complete, "
                + "and unit tests can pass in mocks without starting Spring.");
        post("rahul", "Five habits that made my code reviews faster",
                "Keep pull requests small. Write the why in the description. Run the tests before asking. "
                + "Reply to every comment. Thank the reviewer.\n\nSmall habits, big difference.");
        post("demo", "My first week with Spring Security",
                "Spring Security felt like magic at first. Once I understood the filter chain, form login "
                + "and BCrypt password hashing, it all clicked. Next up: role-based access for admins.");
        post("priya", "Indexing tips for MySQL beginners",
                "Index the columns you filter and join on. Check slow queries with EXPLAIN. "
                + "Avoid indexing every column: each index slows down writes.");
        post("rahul", "A weekend trek to Triund",
                "We started at dawn from McLeodganj. The trail is steep for the last hour, but the view of the "
                + "Dhauladhar range at sunset makes every step worth it.");

        Long first = blogRepository.findByUserUsernameOrderByIdDesc("priya").getLast().getId();
        comments.addComment(first, "This finally made it click for me. Thanks!", "demo");
        comments.addComment(first, "Same here. Testing got so much easier after the switch.", "rahul");
        comments.addComment(first, "Glad it helped!", "priya");
        Long trek = blogRepository.findByUserUsernameOrderByIdDesc("rahul").getFirst().getId();
        comments.addComment(trek, "Adding this to my list for next month.", "priya");
    }

    private void post(String author, String title, String body) {
        BlogRequest request = new BlogRequest();
        request.setTitle(title);
        request.setBody(body);
        blogs.createBlog(request, author);
    }
}
