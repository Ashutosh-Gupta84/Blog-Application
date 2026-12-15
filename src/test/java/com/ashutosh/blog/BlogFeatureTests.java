package com.ashutosh.blog;

import com.ashutosh.blog.entity.Blog;
import com.ashutosh.blog.entity.Comment;
import com.ashutosh.blog.repository.BlogRepository;
import com.ashutosh.blog.repository.CommentRepository;
import com.ashutosh.blog.repository.UserRepository;
import com.ashutosh.blog.service.AuthService;
import com.ashutosh.blog.service.CommentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Explore (search + paging), reading other people's blogs, and comments. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BlogFeatureTests {

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;
    @Autowired BlogRepository blogRepository;
    @Autowired CommentRepository commentRepository;
    @Autowired CommentService commentService;

    @BeforeEach
    void users() {
        authService.registerUser("alice", "alice-pass", "alice-pass");
        authService.registerUser("bob", "bob-pass1", "bob-pass1");
        authService.registerUser("carol", "carol-pass", "carol-pass");
        authService.registerUser("boss", "boss-pass", "boss-pass");
    }

    private Blog blogOf(String username, String title, String body) {
        Blog blog = new Blog();
        blog.setTitle(title);
        blog.setBody(body);
        blog.setUser(userRepository.findByUsername(username).orElseThrow());
        return blogRepository.save(blog);
    }

    @Test
    @WithMockUser("bob")
    void exploreShowsEveryonesBlogsAndSearches() throws Exception {
        blogOf("alice", "Spring Boot tips", "Use constructor injection.");
        blogOf("carol", "Hiking diary", "A long walk in the hills.");

        mvc.perform(get("/blogs/explore"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spring Boot tips")))
                .andExpect(content().string(containsString("Hiking diary")));

        mvc.perform(get("/blogs/explore").param("q", "spring"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spring Boot tips")))
                .andExpect(content().string(not(containsString("Hiking diary"))));

        // searching by author name works too
        mvc.perform(get("/blogs/explore").param("q", "CAROL"))
                .andExpect(content().string(containsString("Hiking diary")))
                .andExpect(content().string(not(containsString("Spring Boot tips"))));
    }

    @Test
    @WithMockUser("bob")
    void explorePagesNineAtATime() throws Exception {
        for (int i = 1; i <= 11; i++) {
            blogOf("alice", "Post number " + i, "Body " + i);
        }
        mvc.perform(get("/blogs/explore"))
                .andExpect(content().string(containsString("Post number 11")))
                .andExpect(content().string(not(containsString("Post number 2<"))))
                .andExpect(content().string(containsString("Page <span>1</span> of <span>2</span>")));
        mvc.perform(get("/blogs/explore").param("page", "1"))
                .andExpect(content().string(containsString("Post number 1<")))
                .andExpect(content().string(containsString("Post number 2<")));
    }

    @Test
    @WithMockUser("bob")
    void anyoneSignedInCanReadAndComment() throws Exception {
        Blog blog = blogOf("alice", "Alice's post", "Hello readers");

        mvc.perform(get("/blogs/{id}", blog.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hello readers")));

        mvc.perform(post("/blogs/{id}/comments", blog.getId()).param("body", "Great post!").with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(commentRepository.findByBlogIdOrderByCreatedAtAscIdAsc(blog.getId()))
                .extracting(c -> c.getAuthor().getUsername() + ": " + c.getBody())
                .containsExactly("bob: Great post!");
    }

    @Test
    @WithMockUser("bob")
    void emptyCommentsAreRejected() throws Exception {
        Blog blog = blogOf("alice", "Post", "Body");
        mvc.perform(post("/blogs/{id}/comments", blog.getId()).param("body", "   ").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash()
                        .attribute("commentError", "A comment can't be empty."));
        assertThat(commentRepository.count()).isZero();
    }

    @Test
    @WithMockUser("carol")
    void strangersCannotDeleteOthersComments() throws Exception {
        Blog blog = blogOf("alice", "Post", "Body");
        Comment comment = commentService.addComment(blog.getId(), "Bob was here", "bob");

        mvc.perform(post("/blogs/{id}/comments/{cid}/delete", blog.getId(), comment.getId()).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(commentRepository.existsById(comment.getId())).isTrue();
    }

    @Test
    @WithMockUser("alice")
    void blogOwnerCanDeleteCommentsOnTheirBlog() throws Exception {
        Blog blog = blogOf("alice", "Post", "Body");
        Comment comment = commentService.addComment(blog.getId(), "Spam", "bob");

        mvc.perform(post("/blogs/{id}/comments/{cid}/delete", blog.getId(), comment.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(commentRepository.existsById(comment.getId())).isFalse();
    }

    @Test
    @WithMockUser(username = "boss", roles = "ADMIN")
    void adminCanDeleteAnyComment() throws Exception {
        Blog blog = blogOf("alice", "Post", "Body");
        Comment comment = commentService.addComment(blog.getId(), "Rude words", "bob");

        mvc.perform(post("/blogs/{id}/comments/{cid}/delete", blog.getId(), comment.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(commentRepository.existsById(comment.getId())).isFalse();
    }

    @Test
    @WithMockUser("alice")
    void deletingABlogAlsoDeletesItsComments() throws Exception {
        Blog blog = blogOf("alice", "Post", "Body");
        commentService.addComment(blog.getId(), "First!", "bob");

        mvc.perform(post("/blogs/{id}/delete", blog.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(blogRepository.existsById(blog.getId())).isFalse();
        assertThat(commentRepository.count()).isZero();
    }

    @Test
    @WithMockUser("bob")
    void newBlogsGetACreationDate() throws Exception {
        mvc.perform(post("/blogs/create").param("title", "Dated").param("body", "Has a date").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(blogRepository.findByUserUsernameOrderByIdDesc("bob").get(0).getCreatedAt()).isNotNull();
    }

    @Test
    @WithMockUser("bob")
    void siteRootOpensExplore() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/blogs/explore"));
    }

    @Test
    void healthCheckIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
