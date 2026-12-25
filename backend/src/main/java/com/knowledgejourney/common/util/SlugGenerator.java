package com.knowledgejourney.common.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugGenerator {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_SLUG_CHARS = Pattern.compile("[^a-z0-9]+");

    private SlugGenerator() {
    }

    public static String from(String source) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Cannot generate a slug from blank text");
        }
        String decomposed = Normalizer.normalize(source.trim(), Normalizer.Form.NFD);
        String asciiFriendly = COMBINING_MARKS.matcher(decomposed).replaceAll("")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
        String dashed = NON_SLUG_CHARS.matcher(asciiFriendly).replaceAll("-");
        String trimmed = dashed.replaceAll("^-+|-+$", "");
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Slug source must contain at least one letter or digit");
        }
        return trimmed;
    }
}
