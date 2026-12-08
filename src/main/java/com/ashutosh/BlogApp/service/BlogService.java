package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.dto.BlogRequest;
import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.entity.User;
import com.ashutosh.BlogApp.repository.BlogRepository;
import com.ashutosh.BlogApp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BlogService {

    private static final int MAX_BODY_LENGTH = 5000;

    private final BlogRepository blogRepository;
    private final UserRepository userRepository;

    public BlogService(BlogRepository blogRepository, UserRepository userRepository) {
        this.blogRepository = blogRepository;
        this.userRepository = userRepository;
    }

    /** Blogs written by the given user, newest first. */
    public List<Blog> getBlogsForUser(String username) {
        return blogRepository.findByUserUsernameOrderByIdDesc(username);
    }

    /** Every blog on the site, newest first (admin only). */
    public List<Blog> getAllBlogs() {
        return blogRepository.findAllByOrderByIdDesc();
    }

    /** Admins can remove any blog, for moderation. */
    public void deleteAnyBlog(Long id) {
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found"));
        blogRepository.delete(blog);
    }

    public long countBlogsOf(String username) {
        return blogRepository.countByUserUsername(username);
    }

    /** Returns the blog if it exists and belongs to the user; 404 or 403 otherwise. */
    public Blog getOwnedBlog(Long id, String username) {
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found"));
        if (!blog.getUser().getUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only change your own blogs");
        }
        return blog;
    }

    public void createBlog(BlogRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));

        Blog blog = new Blog();
        blog.setTitle(requireText(request.getTitle(), "Title", 255));
        blog.setBody(requireText(request.getBody(), "Body", MAX_BODY_LENGTH));
        blog.setUser(user);
        blogRepository.save(blog);
    }

    public void updateBlog(Long id, String body, String username) {
        Blog blog = getOwnedBlog(id, username);
        blog.setBody(requireText(body, "Body", MAX_BODY_LENGTH));
        blogRepository.save(blog);
    }

    public void deleteBlog(Long id, String username) {
        blogRepository.delete(getOwnedBlog(id, username));
    }

    private static String requireText(String value, String field, int maxLength) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
        if (text.length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be at most " + maxLength + " characters");
        }
        return text;
    }
}
