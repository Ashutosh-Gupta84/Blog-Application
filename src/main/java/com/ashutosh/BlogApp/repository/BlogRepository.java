package com.ashutosh.BlogApp.repository;

import com.ashutosh.BlogApp.entity.Blog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BlogRepository extends JpaRepository<Blog, Long> {
    List<Blog> findByUserUsernameOrderByIdDesc(String username);

    List<Blog> findAllByOrderByIdDesc();

    long countByUserUsername(String username);

    /** Blogs whose title, body or author contains the text (case-insensitive). */
    @Query("select b from Blog b where lower(b.title) like lower(concat('%', :q, '%')) "
            + "or lower(b.body) like lower(concat('%', :q, '%')) "
            + "or lower(b.user.username) like lower(concat('%', :q, '%'))")
    Page<Blog> search(@Param("q") String q, Pageable pageable);
}
