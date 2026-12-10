package com.ashutosh.blog;

import com.ashutosh.blog.entity.Blog;
import com.ashutosh.blog.entity.User;
import com.ashutosh.blog.repository.BlogRepository;
import com.ashutosh.blog.repository.UserRepository;
import com.ashutosh.blog.service.AuthService;
import com.ashutosh.blog.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BlogSecurityTests {

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;
    @Autowired BlogRepository blogRepository;
    @Autowired ReportService reportService;

    @BeforeEach
    void users() {
        authService.registerUser("alice", "alice-pass", "alice-pass");
        authService.registerUser("bob", "bob-pass1", "bob-pass1");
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
    void passwordsAreStoredAsBCryptHashes() {
        User alice = userRepository.findByUsername("alice").orElseThrow();
        assertThat(alice.getPassword()).startsWith("$2").isNotEqualTo("alice-pass");
    }

    @Test
    void anonymousVisitorsAreSentToLogin() throws Exception {
        mvc.perform(get("/blogs/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    void loginWorksWithCorrectPasswordOnly() throws Exception {
        mvc.perform(formLogin("/auth/login").user("alice").password("alice-pass")).andExpect(authenticated());
        mvc.perform(formLogin("/auth/login").user("alice").password("wrong")).andExpect(unauthenticated());
    }

    @Test
    void signupRejectsMismatchedPasswords() throws Exception {
        mvc.perform(post("/auth/signup").with(csrf())
                        .param("username", "carol").param("password", "abcdef").param("confirm-password", "abcdeX"))
                .andExpect(status().isOk());
        assertThat(userRepository.findByUsername("carol")).isEmpty();
    }

    @Test
    @WithMockUser(username = "alice")
    void newBlogBelongsToTheLoggedInUser() throws Exception {
        mvc.perform(post("/blogs/create").with(csrf()).param("title", "Hello").param("body", "First post"))
                .andExpect(status().is3xxRedirection());
        assertThat(blogRepository.findByUserUsernameOrderByIdDesc("alice"))
                .extracting(Blog::getTitle).containsExactly("Hello");
    }

    @Test
    @WithMockUser(username = "bob")
    void usersCannotEditOrDeleteOthersBlogs() throws Exception {
        Blog alicesBlog = blogOf("alice", "Mine", "Alice's text");
        mvc.perform(get("/blogs/{id}/edit", alicesBlog.getId())).andExpect(status().isForbidden());
        mvc.perform(post("/blogs/{id}/delete", alicesBlog.getId()).with(csrf())).andExpect(status().isForbidden());
        assertThat(blogRepository.findById(alicesBlog.getId())).isPresent();
    }

    @Test
    @WithMockUser(username = "alice")
    void formsWithoutCsrfTokenAreRejected() throws Exception {
        long before = blogRepository.count();
        mvc.perform(post("/blogs/create").param("title", "x").param("body", "y"))
                .andExpect(redirectedUrl("/auth/login?expired=true"));
        assertThat(blogRepository.count()).isEqualTo(before);
    }

    @Test
    void configuredAdminGetsAdminRoleOnSignup() {
        assertThat(userRepository.findByUsername("boss").orElseThrow().getRole()).isEqualTo("ADMIN");
        assertThat(userRepository.findByUsername("alice").orElseThrow().getRole()).isEqualTo("USER");
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void regularUsersCannotOpenAdminPanel() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "boss", roles = "ADMIN")
    void adminCanSeeAndRemoveAnyBlog() throws Exception {
        Blog blog = blogOf("alice", "Spam", "spam spam");
        mvc.perform(get("/admin")).andExpect(status().isOk());
        mvc.perform(post("/admin/blogs/{id}/delete", blog.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(blogRepository.findById(blog.getId())).isEmpty();
    }

    @Test
    void reportCountsOnlyTheUsersOwnWords() {
        blogOf("alice", "A", "spring spring spring boot");
        blogOf("bob", "B", "django django django django");
        Map<String, Long> report = reportService.getTopFrequentWords("alice");
        assertThat(report).containsEntry("spring", 3L).doesNotContainKey("django");
    }

    @Test
    void reportIgnoresCommonWords() {
        blogOf("alice", "A", "The cache and the queue and the cache");
        Map<String, Long> report = reportService.getTopFrequentWords("alice");
        assertThat(report).containsEntry("cache", 2L).containsKey("queue")
                .doesNotContainKeys("the", "and");
    }

    @Test
    void staleLoginFormRedirectsToLoginWithMessage() throws Exception {
        mvc.perform(post("/auth/login").param("username", "demo").param("password", "demo12345")
                        .with(csrf().useInvalidToken()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?expired=true"));
    }

    @Test
    void loginPageShowsExpiredMessage() throws Exception {
        mvc.perform(get("/auth/login").param("expired", "true"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Your session expired")));
    }
}
