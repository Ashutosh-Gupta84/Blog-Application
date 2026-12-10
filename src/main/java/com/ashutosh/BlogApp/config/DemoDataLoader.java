package com.ashutosh.BlogApp.config;

import com.ashutosh.BlogApp.dto.BlogRequest;
import com.ashutosh.BlogApp.repository.BlogRepository;
import com.ashutosh.BlogApp.service.AuthService;
import com.ashutosh.BlogApp.service.BlogService;
import com.ashutosh.BlogApp.service.CommentService;
import com.ashutosh.BlogApp.service.LikeService;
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
    private final LikeService likes;

    public DemoDataLoader(AuthService auth, BlogService blogs, CommentService comments, BlogRepository blogRepository,
                          LikeService likes) {
        this.likes = likes;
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
                "Code review used to take me days. These five habits cut it to hours:\n\n"
                + "1. **Keep pull requests small**: one idea per PR.\n"
                + "2. **Write the why** in the description, not just the what.\n"
                + "3. **Run the tests** before asking anyone to look.\n"
                + "4. **Reply to every comment**, even with a simple *done*.\n"
                + "5. **Thank the reviewer.**\n\n"
                + "> Small habits, big difference.");
        post("demo", "My first week with Spring Security",
                "Spring Security felt like magic at first. Once I understood the filter chain, form login "
                + "and BCrypt password hashing, it all clicked. Next up: role-based access for admins.");
        post("priya", "Indexing tips for MySQL beginners",
                "## Start with your WHERE clauses\n\n"
                + "Index the columns you **filter and join on**. Then check a slow query with `EXPLAIN`:\n\n"
                + "```sql\nEXPLAIN SELECT * FROM orders WHERE customer_id = 42;\n```\n\n"
                + "If the `type` column says `ALL`, MySQL is scanning the whole table.\n\n"
                + "## Don't index everything\n\n"
                + "- Each index slows down inserts and updates\n"
                + "- Indexes on low-variety columns (like `status`) rarely help\n"
                + "- Composite indexes work left to right\n\n"
                + "More in the [MySQL docs](https://dev.mysql.com/doc/refman/9.7/en/optimization-indexes.html).");
        post("rahul", "A weekend trek to Triund",
                "We started at dawn from McLeodganj. The trail is steep for the last hour, but the view of the "
                + "Dhauladhar range at sunset makes every step worth it.");

        Long first = blogRepository.findByUserUsernameOrderByIdDesc("priya").getLast().getId();
        comments.addComment(first, "This finally made it click for me. Thanks!", "demo");
        comments.addComment(first, "Same here. Testing got so much easier after the switch.", "rahul");
        comments.addComment(first, "Glad it helped!", "priya");
        Long trek = blogRepository.findByUserUsernameOrderByIdDesc("rahul").getFirst().getId();
        comments.addComment(trek, "Adding this to my list for next month.", "priya");

        for (var blog : blogRepository.findAll()) {
            for (String fan : new String[]{"demo", "priya", "rahul", "admin"}) {
                // Spread the likes so posts don't all show the same number.
                if (!fan.equals(blog.getUser().getUsername()) && (blog.getId() + fan.length()) % 3 != 0) {
                    likes.toggle(blog.getId(), fan);
                }
            }
        }
    }

    private void post(String author, String title, String body) {
        BlogRequest request = new BlogRequest();
        request.setTitle(title);
        request.setBody(body);
        blogs.createBlog(request, author);
    }
}
