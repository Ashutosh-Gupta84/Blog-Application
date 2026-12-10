package com.ashutosh.blog;

import com.ashutosh.blog.entity.Blog;
import com.ashutosh.blog.repository.BlogRepository;
import com.ashutosh.blog.repository.PostLikeRepository;
import com.ashutosh.blog.repository.UserRepository;
import com.ashutosh.blog.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Markdown on the post page, likes, and the JSON API. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LikesAndApiTests {

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;
    @Autowired BlogRepository blogRepository;
    @Autowired PostLikeRepository likeRepository;

    private Blog post;

    @BeforeEach
    void setUp() {
        authService.registerUser("alice", "alice-pass", "alice-pass");
        authService.registerUser("bob", "bob-pass1", "bob-pass1");
        Blog blog = new Blog();
        blog.setTitle("Markdown post");
        blog.setBody("## Heading\n\nSome **bold** text <script>alert(1)</script>");
        blog.setUser(userRepository.findByUsername("alice").orElseThrow());
        post = blogRepository.save(blog);
    }

    @Test
    @WithMockUser("bob")
    void postPageRendersMarkdownSafely() throws Exception {
        mvc.perform(get("/blogs/{id}", post.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<h2>Heading</h2>")))
                .andExpect(content().string(containsString("<strong>bold</strong>")))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));
    }

    @Test
    @WithMockUser("bob")
    void likeThenUnlike() throws Exception {
        mvc.perform(post("/blogs/{id}/like", post.getId()).with(csrf()))
                .andExpect(redirectedUrl("/blogs/" + post.getId() + "#like"));
        assertThat(likeRepository.countByBlogId(post.getId())).isEqualTo(1);
        mvc.perform(get("/blogs/{id}", post.getId())).andExpect(content().string(containsString("like-btn liked")));

        mvc.perform(post("/blogs/{id}/like", post.getId()).with(csrf()));
        assertThat(likeRepository.countByBlogId(post.getId())).isZero();
    }

    @Test
    @WithMockUser("bob")
    void likeNeedsTheCsrfToken() throws Exception {
        mvc.perform(post("/blogs/{id}/like", post.getId()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/auth/login?expired=true"));
        assertThat(likeRepository.countByBlogId(post.getId())).isZero();
    }

    @Test
    @WithMockUser("bob")
    void likeCountShowsOnExplore() throws Exception {
        mvc.perform(post("/blogs/{id}/like", post.getId()).with(csrf()));
        mvc.perform(get("/blogs/explore"))
                .andExpect(content().string(containsString("Some bold text")))
                .andExpect(content().string(containsString("♥ <span>1</span>")));
    }

    @Test
    @WithMockUser("alice")
    void deletingAPostRemovesItsLikes() throws Exception {
        likeRepository.save(new com.ashutosh.blog.entity.PostLike(post, userRepository.findByUsername("bob").orElseThrow()));
        mvc.perform(post("/blogs/{id}/delete", post.getId()).with(csrf())).andExpect(status().is3xxRedirection());
        assertThat(blogRepository.findById(post.getId())).isEmpty();
        assertThat(likeRepository.countByBlogId(post.getId())).isZero();
    }

    @Test
    void apiNeedsLogin() throws Exception {
        mvc.perform(get("/api/posts").accept(MediaType.APPLICATION_JSON)).andExpect(status().isUnauthorized());
    }

    @Test
    void apiListsAndSearchesPostsWithBasicAuth() throws Exception {
        mvc.perform(get("/api/posts").param("q", "markdown").with(httpBasic("bob", "bob-pass1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.posts[0].title").value("Markdown post"))
                .andExpect(jsonPath("$.posts[0].author").value("alice"))
                .andExpect(jsonPath("$.posts[0].excerpt").value(containsString("Heading. Some bold text")))
                .andExpect(jsonPath("$.posts[0].likes").value(0));
    }

    @Test
    void apiReturnsOnePostWithHtml() throws Exception {
        mvc.perform(get("/api/posts/{id}", post.getId()).with(httpBasic("bob", "bob-pass1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markdown").value(containsString("**bold**")))
                .andExpect(jsonPath("$.html").value(containsString("<strong>bold</strong>")))
                .andExpect(jsonPath("$.comments").isArray());
        mvc.perform(get("/api/posts/{id}", 999_999).with(httpBasic("bob", "bob-pass1")))
                .andExpect(status().isNotFound());
    }
}
