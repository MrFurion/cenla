package trubetski.by.cenla.util;

import trubetski.by.cenla.exception.IllegalLanguageException;

public class ValidateLanguage {
    public static void validateLanguage(String lang) {
        if (!"en".equals(lang) && !"ru".equals(lang)) {
            throw new IllegalLanguageException();
        }
    }
}
