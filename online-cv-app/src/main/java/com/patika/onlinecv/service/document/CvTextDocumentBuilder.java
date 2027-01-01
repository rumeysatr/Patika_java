package com.patika.onlinecv.service.document;

import java.util.Locale;

import org.springframework.util.StringUtils;

/**
 * Small fluent Builder that assembles a plain-text CV document with consistent spacing.
 */
public class CvTextDocumentBuilder {

    private static final String RULE = "------------------------------------------------------------";
    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

    private final StringBuilder content = new StringBuilder();

    public CvTextDocumentBuilder heading(String text) {
        if (StringUtils.hasText(text)) {
            content.append(text.trim().toUpperCase(TURKISH)).append('\n');
        }
        return this;
    }

    public CvTextDocumentBuilder subheading(String text) {
        if (StringUtils.hasText(text)) {
            content.append(text.trim()).append('\n');
        }
        return this;
    }

    public CvTextDocumentBuilder line(String text) {
        if (StringUtils.hasText(text)) {
            content.append(text.trim()).append('\n');
        }
        return this;
    }

    public CvTextDocumentBuilder blank() {
        if (content.length() > 0 && content.charAt(content.length() - 1) != '\n') {
            content.append('\n');
        }
        content.append('\n');
        return this;
    }

    public CvTextDocumentBuilder section(String title) {
        blank();
        content.append(title.toUpperCase(TURKISH)).append('\n');
        content.append(RULE).append('\n');
        return this;
    }

    public CvTextDocumentBuilder paragraph(String text) {
        if (StringUtils.hasText(text)) {
            content.append(text.trim()).append('\n');
        }
        return this;
    }

    public String build() {
        return content.toString().stripTrailing() + System.lineSeparator();
    }
}
