package br.com.forjaflow.shared.application;

import java.text.Normalizer;
import java.util.Locale;

public final class SkuNaming {
    private SkuNaming() {
    }

    public static String prefixFromName(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (normalized.isEmpty()) return "PROD";
        String firstWord = normalized.split("-")[0];
        return firstWord.substring(0, Math.min(firstWord.length(), 12));
    }
}
