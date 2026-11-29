package com.example.mynotes.domain.usecase;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Thẻ ghi chú: nhập "toán, #ôn thi; kiểm tra" → ["toán", "ôn thi", "kiểm tra"]. */
public final class Tags {
    public static final String SEPARATOR = ", ";

    private Tags() {
    }

    public static List<String> parse(@Nullable String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null) {
            return result;
        }
        Set<String> seen = new HashSet<>();
        for (String part : raw.split("[,;\\n]")) {
            String tag = part.trim();
            while (tag.startsWith("#")) {
                tag = tag.substring(1).trim();
            }
            if (tag.isEmpty()) {
                continue;
            }
            if (seen.add(tag.toLowerCase(Locale.ROOT))) {
                result.add(tag);
            }
        }
        return result;
    }

    public static String normalize(@Nullable String raw) {
        return String.join(SEPARATOR, parse(raw));
    }

    /** tag null/blank nghĩa là không lọc theo thẻ. */
    public static boolean hasTag(@Nullable String stored, @Nullable String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return true;
        }
        String wanted = tag.trim();
        for (String t : parse(stored)) {
            if (t.equalsIgnoreCase(wanted)) {
                return true;
            }
        }
        return false;
    }

    /** Tất cả thẻ khác nhau (không phân biệt hoa/thường), sắp xếp theo chữ cái. */
    public static List<String> collect(Collection<String> storedValues) {
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String stored : storedValues) {
            for (String t : parse(stored)) {
                if (seen.add(t.toLowerCase(Locale.ROOT))) {
                    result.add(t);
                }
            }
        }
        result.sort((a, b) -> TextMatcher.fold(a).compareTo(TextMatcher.fold(b)));
        return result;
    }
}
