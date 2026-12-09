package com.ashutosh.BlogApp.service;

import com.ashutosh.BlogApp.entity.Blog;
import com.ashutosh.BlogApp.repository.BlogRepository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final int TOP_N = 5;

    // Common English words that would otherwise dominate every report
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "are", "but", "not", "you", "your", "with", "this", "that", "from",
            "have", "has", "had", "was", "were", "will", "would", "can", "could", "should", "into",
            "about", "than", "then", "them", "they", "their", "there", "what", "which", "when",
            "where", "who", "how", "all", "any", "out", "our", "its", "also", "just", "more",
            "most", "some", "such", "only", "own", "same", "too", "very", "via", "his", "her",
            "she", "him", "been", "being", "does", "did", "doing", "each", "few", "both", "other",
            "over", "under", "again", "once", "here", "why", "because", "while", "these", "those",
            "make", "makes", "made", "use", "uses", "using", "get", "gets", "one", "way");

    private final BlogRepository blogRepository;

    public ReportService(BlogRepository blogRepository) {
        this.blogRepository = blogRepository;
    }

    /** Top 5 most frequent meaningful words (longer than 2 letters, common words excluded) across the given user's blogs. */
    public Map<String, Long> getTopFrequentWords(String username) {
        String allContent = blogRepository.findByUserUsernameOrderByIdDesc(username).stream()
                .map(Blog::getBody)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));

        Map<String, Long> wordFrequency = Arrays.stream(allContent.toLowerCase().split("[^\\p{L}\\p{N}']+"))
                .filter(word -> word.length() > 2 && !STOP_WORDS.contains(word))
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
