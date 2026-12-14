package com.gym.app.utils;

import java.text.Normalizer;
import java.util.Locale;

public final class SearchText {
    private SearchText() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        String lowerCase = value.toLowerCase(Locale.ROOT).replace('\u0111', 'd');
        String decomposed = Normalizer.normalize(lowerCase, Normalizer.Form.NFD);
        StringBuilder normalized = new StringBuilder(decomposed.length());
        for (int offset = 0; offset < decomposed.length();) {
            int codePoint = decomposed.codePointAt(offset);
            int type = Character.getType(codePoint);
            if (type != Character.NON_SPACING_MARK
                    && type != Character.COMBINING_SPACING_MARK
                    && type != Character.ENCLOSING_MARK) {
                normalized.appendCodePoint(codePoint);
            }
            offset += Character.charCount(codePoint);
        }
        return normalized.toString();
    }

    public static boolean contains(String value, String query) {
        return value != null && normalize(value).contains(normalize(query));
    }
}
