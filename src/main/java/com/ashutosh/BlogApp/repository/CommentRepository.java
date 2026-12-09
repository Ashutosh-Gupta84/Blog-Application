package com.ashutosh.BlogApp.repository;

import com.ashutosh.BlogApp.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByBlogIdOrderByCreatedAtAscIdAsc(Long blogId);

    /** Rows of [blogId, commentCount] for the given blogs. */
    @Query("select c.blog.id, count(c) from Comment c where c.blog.id in :blogIds group by c.blog.id")
    List<Object[]> countByBlogIds(@Param("blogIds") Collection<Long> blogIds);
}
