package com.appfitness.identity;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Normaliza el correo para que mayúsculas, espacios y variantes Unicode no creen cuentas distintas (AUT-11). */
public final class EmailNormalizer {
    private static final Pattern SHAPE = Pattern.compile("^[^@\\s]{1,64}@[^@\\s]+\\.[^@\\s]+$");

    private EmailNormalizer() {}

    public static Optional<String> normalize(String raw) {
        if (raw == null) return Optional.empty();
        String n = Normalizer.normalize(raw.strip(), Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        if (n.length() > 254 || !SHAPE.matcher(n).matches()) return Optional.empty();
        return Optional.of(n);
    }
}
