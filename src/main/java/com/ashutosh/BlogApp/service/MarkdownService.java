package com.ashutosh.BlogApp.service;

import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Turns blog posts written in Markdown into HTML. Safe to show unescaped: any HTML typed into a
 * post is escaped, and links like "javascript:..." are removed, so posts can't run scripts.
 */
@Service
public class MarkdownService {

    private final Parser parser;
    private final HtmlRenderer html;
    private final TextContentRenderer text;

    public MarkdownService() {
        List<Extension> extensions = List.of(AutolinkExtension.create());
        this.parser = Parser.builder().extensions(extensions).build();
        this.html = HtmlRenderer.builder()
                .extensions(extensions)
                .escapeHtml(true)
                .sanitizeUrls(true)
                .softbreak("<br>")
                .build();
        this.text = TextContentRenderer.builder().build();
    }

    public String toHtml(String markdown) {
        Node document = parser.parse(markdown == null ? "" : markdown);
        return html.render(document);
    }

    /** Plain-text preview for cards and the API, without Markdown symbols. */
    public String excerpt(String markdown, int maxLength) {
        String rendered = text.render(parser.parse(markdown == null ? "" : markdown));
        // Each heading, paragraph or list item is on its own line. Join them into sentences, so a
        // heading doesn't run straight into the text after it.
        StringBuilder plain = new StringBuilder();
        for (String line : rendered.split("\\n+")) {
            String part = line.replaceAll("\\s+", " ").trim();
            if (part.isEmpty()) {
                continue;
            }
            if (!plain.isEmpty()) {
                char last = plain.charAt(plain.length() - 1);
                if (".!?:;…".indexOf(last) < 0) {
                    plain.append('.');
                }
                plain.append(' ');
            }
            plain.append(part);
        }
        return plain.length() <= maxLength ? plain.toString() : plain.substring(0, maxLength - 1).trim() + "…";
    }
}
