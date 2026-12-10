package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.dto.BlogRequest;
import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.entity.User;
import com.ashutosh.BlogApp.repository.BlogRepository;
import com.ashutosh.BlogApp.repository.CommentRepository;
import com.ashutosh.BlogApp.repository.PostLikeRepository;
import com.ashutosh.BlogApp.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BlogService {

    private static final int MAX_BODY_LENGTH = 5000;
    static final int EXPLORE_PAGE_SIZE = 9;

    private final BlogRepository blogRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository likeRepository;

    public BlogService(BlogRepository blogRepository, UserRepository userRepository, CommentRepository commentRepository,
                       PostLikeRepository likeRepository) {
        this.blogRepository = blogRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.likeRepository = likeRepository;
    }

    /** Everyone's blogs, newest first, optionally filtered by a search text. */
    public Page<Blog> explore(String query, int page) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), EXPLORE_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        String q = query == null ? "" : query.trim();
        return q.isEmpty() ? blogRepository.findAll(pageable) : blogRepository.search(q, pageable);
    }

    /** Any signed-in user can read any blog. */
    public Blog getBlog(Long id) {
        return blogRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found"));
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
    @Transactional
    public void deleteAnyBlog(Long id) {
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found"));
        commentRepository.deleteAll(commentRepository.findByBlogIdOrderByCreatedAtAscIdAsc(blog.getId()));
        likeRepository.deleteAll(likeRepository.findByBlogId(blog.getId()));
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

    @Transactional
    public void deleteBlog(Long id, String username) {
        Blog blog = getOwnedBlog(id, username);
        commentRepository.deleteAll(commentRepository.findByBlogIdOrderByCreatedAtAscIdAsc(blog.getId()));
        likeRepository.deleteAll(likeRepository.findByBlogId(blog.getId()));
        blogRepository.delete(blog);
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
