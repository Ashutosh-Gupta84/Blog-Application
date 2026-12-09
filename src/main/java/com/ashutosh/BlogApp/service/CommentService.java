package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.entity.Comment;
import com.ashutosh.BlogApp.entity.User;
import com.ashutosh.BlogApp.repository.BlogRepository;
import com.ashutosh.BlogApp.repository.CommentRepository;
import com.ashutosh.BlogApp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CommentService {

    static final int MAX_COMMENT_LENGTH = 1000;

    private final CommentRepository commentRepository;
    private final BlogRepository blogRepository;
    private final UserRepository userRepository;

    public CommentService(CommentRepository commentRepository, BlogRepository blogRepository, UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.blogRepository = blogRepository;
        this.userRepository = userRepository;
    }

    public List<Comment> getComments(Long blogId) {
        return commentRepository.findByBlogIdOrderByCreatedAtAscIdAsc(blogId);
    }

    /** Comment counts keyed by blog id; blogs without comments are left out. */
    public Map<Long, Long> countFor(Collection<Long> blogIds) {
        Map<Long, Long> counts = new HashMap<>();
        if (!blogIds.isEmpty()) {
            for (Object[] row : commentRepository.countByBlogIds(blogIds)) {
                counts.put((Long) row[0], (Long) row[1]);
            }
        }
        return counts;
    }

    @Transactional
    public Comment addComment(Long blogId, String body, String username) {
        Blog blog = blogRepository.findById(blogId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found"));
        User author = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        String text = body == null ? "" : body.trim();
        if (text.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment cannot be empty");
        }
        if (text.length() > MAX_COMMENT_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment must be at most " + MAX_COMMENT_LENGTH + " characters");
        }
        Comment comment = new Comment();
        comment.setBlog(blog);
        comment.setAuthor(author);
        comment.setBody(text);
        return commentRepository.save(comment);
    }

    /** The comment's author, the blog's owner and admins can delete a comment. */
    @Transactional
    public void deleteComment(Long blogId, Long commentId, String username, boolean isAdmin) {
        Comment comment = commentRepository.findById(commentId)
                .filter(c -> c.getBlog().getId().equals(blogId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
        boolean isAuthor = comment.getAuthor().getUsername().equals(username);
        boolean isBlogOwner = comment.getBlog().getUser().getUsername().equals(username);
        if (!isAuthor && !isBlogOwner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can't delete this comment");
        }
        commentRepository.delete(comment);
    }
}
