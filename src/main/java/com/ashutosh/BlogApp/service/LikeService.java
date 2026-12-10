package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.entity.PostLike;
import com.ashutosh.BlogApp.entity.User;
import com.ashutosh.BlogApp.repository.BlogRepository;
import com.ashutosh.BlogApp.repository.PostLikeRepository;
import com.ashutosh.BlogApp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Service
public class LikeService {

    private final PostLikeRepository likes;
    private final BlogRepository blogs;
    private final UserRepository users;

    public LikeService(PostLikeRepository likes, BlogRepository blogs, UserRepository users) {
        this.likes = likes;
        this.blogs = blogs;
        this.users = users;
    }

    /** Likes the blog, or removes the like if the user already liked it. Returns true if it is now liked. */
    @Transactional
    public boolean toggle(Long blogId, String username) {
        var existing = likes.findByBlogIdAndUserUsername(blogId, username);
        if (existing.isPresent()) {
            likes.delete(existing.get());
            return false;
        }
        Blog blog = blogs.findById(blogId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found"));
        User user = users.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        likes.save(new PostLike(blog, user));
        return true;
    }

    public boolean likedBy(Long blogId, String username) {
        return likes.findByBlogIdAndUserUsername(blogId, username).isPresent();
    }

    public long count(Long blogId) {
        return likes.countByBlogId(blogId);
    }

    public Map<Long, Long> countFor(Collection<Long> blogIds) {
        Map<Long, Long> counts = new HashMap<>();
        if (!blogIds.isEmpty()) {
            for (Object[] row : likes.countByBlogIds(blogIds)) {
                counts.put((Long) row[0], (Long) row[1]);
            }
        }
        return counts;
    }
}
