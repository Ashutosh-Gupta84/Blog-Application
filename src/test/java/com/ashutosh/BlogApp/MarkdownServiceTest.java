package com.ashutosh.BlogApp;

import com.ashutosh.BlogApp.service.MarkdownService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Markdown is rendered, but nothing in a post can run as script. */
class MarkdownServiceTest {

    private final MarkdownService markdown = new MarkdownService();

    @Test
    void rendersCommonFormatting() {
        String html = markdown.toHtml("## Tips\n\n**bold**, *italic* and `code`\n\n- one\n- two");
        assertThat(html).contains("<h2>Tips</h2>", "<strong>bold</strong>", "<em>italic</em>",
                "<code>code</code>", "<li>one</li>");
    }

    @Test
    void htmlTypedIntoAPostIsEscaped() {
        String html = markdown.toHtml("Hello <script>alert('x')</script> <img src=x onerror=alert(1)>");
        assertThat(html).doesNotContain("<script>").doesNotContain("<img");
        assertThat(html).contains("&lt;script&gt;");
    }

    @Test
    void javascriptLinksAreRemoved() {
        String html = markdown.toHtml("[click me](javascript:alert(1))");
        assertThat(html).doesNotContain("javascript:");
        assertThat(markdown.toHtml("[docs](https://spring.io)")).contains("href=\"https://spring.io\"");
    }

    @Test
    void bareLinksBecomeClickable() {
        // User links also get rel="nofollow", so spam links don't gain search ranking.
        assertThat(markdown.toHtml("See https://dev.mysql.com for more"))
                .contains("href=\"https://dev.mysql.com\"", "rel=\"nofollow\"");
    }

    @Test
    void excerptIsPlainTextAndShortened() {
        String excerpt = markdown.excerpt("## Title\n\n**Bold** text with `code`. " + "word ".repeat(100), 60);
        assertThat(excerpt).doesNotContain("**", "##", "`").startsWith("Title. Bold text with");
        assertThat(excerpt).hasSizeLessThanOrEqualTo(60).endsWith("…");
    }
}
