package com.ashutosh.BlogApp.repository;

import com.ashutosh.BlogApp.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    Optional<PostLike> findByBlogIdAndUserUsername(Long blogId, String username);

    long countByBlogId(Long blogId);

    List<PostLike> findByBlogId(Long blogId);

    /** [blogId, likeCount] pairs, for showing counts on a page of cards in one query. */
    @Query("select l.blog.id, count(l) from PostLike l where l.blog.id in :ids group by l.blog.id")
    List<Object[]> countByBlogIds(@Param("ids") Collection<Long> ids);
}
