package com.ashutosh.blog;

import com.ashutosh.blog.entity.Blog;
import com.ashutosh.blog.entity.User;
import com.ashutosh.blog.repository.BlogRepository;
import com.ashutosh.blog.repository.UserRepository;
import com.ashutosh.blog.service.AuthService;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Invalid forms come back with the user's text and a message next to the field, not an error page. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FormValidationTests {

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;
    @Autowired BlogRepository blogRepository;

    @BeforeEach
    void users() {
        authService.registerUser("writer", "secret1", "secret1");
    }

    @Test
    @WithMockUser("writer")
    void blankTitleShowsTheFormAgainWithTheTextKept() throws Exception {
        long before = blogRepository.count();
        mvc.perform(post("/blogs/create").with(csrf()).param("title", "   ").param("body", "My draft text"))
                .andExpect(status().isOk())
                .andExpect(view().name("createBlog"))
                .andExpect(model().attributeHasFieldErrors("blogRequest", "title"))
                .andExpect(content().string(containsString("Please give your post a title.")))
                .andExpect(content().string(containsString("My draft text")));
        assertThat(blogRepository.count()).isEqualTo(before);
    }

    @Test
    @WithMockUser("writer")
    void tooLongBodyIsRejectedOnTheForm() throws Exception {
        mvc.perform(post("/blogs/create").with(csrf()).param("title", "Long").param("body", "x".repeat(5001)))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("blogRequest", "body"));
    }

    @Test
    @WithMockUser("writer")
    void blankEditKeepsTheOldTextAndShowsAMessage() throws Exception {
        User writer = userRepository.findByUsername("writer").orElseThrow();
        Blog blog = new Blog();
        blog.setTitle("Original");
        blog.setBody("Original body");
        blog.setUser(writer);
        blog = blogRepository.save(blog);

        mvc.perform(post("/blogs/{id}/update", blog.getId()).with(csrf()).param("body", "  "))
                .andExpect(status().isOk())
                .andExpect(view().name("editBlog"))
                .andExpect(content().string(containsString("A post can&#39;t be empty.")));
        assertThat(blogRepository.findById(blog.getId()).orElseThrow().getBody()).isEqualTo("Original body");
    }
}
