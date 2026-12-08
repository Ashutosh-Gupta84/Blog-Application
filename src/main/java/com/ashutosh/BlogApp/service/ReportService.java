package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.repository.BlogRepository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final int TOP_N = 5;

    private final BlogRepository blogRepository;

    public ReportService(BlogRepository blogRepository) {
        this.blogRepository = blogRepository;
    }

    /** Top 5 most frequent words (longer than 2 letters) across the given user's blogs. */
    public Map<String, Long> getTopFrequentWords(String username) {
        String allContent = blogRepository.findByUserUsernameOrderByIdDesc(username).stream()
                .map(Blog::getBody)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));

        Map<String, Long> wordFrequency = Arrays.stream(allContent.toLowerCase().split("[^\\p{L}\\p{N}']+"))
                .filter(word -> word.length() > 2)
                .collect(Collectors.groupingBy(word -> word, Collectors.counting()));

        return wordFrequency.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.<String, Long>comparingByKey()))
                .limit(TOP_N)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));
    }
}
