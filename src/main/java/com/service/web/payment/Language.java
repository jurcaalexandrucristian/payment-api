package com.service.web.payment;

import java.util.Locale;

public enum Language {
    EN(Locale.ENGLISH),
    DE(Locale.GERMAN),
    RO(Locale.forLanguageTag("ro"));

    private final Locale locale;

    Language(Locale locale) {
        this.locale = locale;
    }

    public Locale locale() {
        return locale;
    }

    public static Language fromTag(String tag) {
        if (tag == null || tag.isBlank())
            return EN;
        String primary = tag.trim().split("[-_]")[0].toUpperCase(Locale.ROOT);
        for (Language language : values())
            if (language.name().equals(primary))
                return language;
        return EN;
    }
}
