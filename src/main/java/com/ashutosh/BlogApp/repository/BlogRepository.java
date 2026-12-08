package com.ashutosh.BlogApp.repository;

import com.ashutosh.BlogApp.entity.Blog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BlogRepository extends JpaRepository<Blog, Long> {
    List<Blog> findByUserUsernameOrderByIdDesc(String username);

    List<Blog> findAllByOrderByIdDesc();

    long countByUserUsername(String username);
}
