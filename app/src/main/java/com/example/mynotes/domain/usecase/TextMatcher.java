package com.example.mynotes.domain.usecase;

import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Tìm kiếm không phân biệt hoa/thường và không phân biệt dấu tiếng Việt
 * ("toan" khớp "Toán", "dai so" khớp "Đại số"). Mọi từ khóa phải xuất hiện.
 */
public final class TextMatcher {
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private TextMatcher() {
    }

    public static String fold(@Nullable String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String lower = value.toLowerCase(Locale.ROOT);
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("").replace('đ', 'd');
    }

    public static List<String> keywords(@Nullable String query) {
        List<String> result = new ArrayList<>();
        String folded = fold(query).trim();
        if (folded.isEmpty()) {
            return result;
        }
        for (String part : WHITESPACE.split(folded)) {
            if (!part.isEmpty()) {
                result.add(part);
            }
        }
        return result;
    }

    public static boolean matchesAll(@Nullable String haystack, List<String> keywords) {
        if (keywords.isEmpty()) {
            return true;
        }
        String folded = fold(haystack);
        for (String keyword : keywords) {
            if (!folded.contains(keyword)) {
                return false;
            }
        }
        return true;
    }
}
