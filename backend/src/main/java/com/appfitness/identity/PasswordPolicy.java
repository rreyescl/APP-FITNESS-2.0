package com.appfitness.identity;

import com.appfitness.common.AppProperties;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Mínimo 10 caracteres, sin reglas de composición, rechazo de contraseñas comunes (lista local) (CA-17). */
@Component
public class PasswordPolicy {
    private final int min;
    private final int max;
    private final Set<String> common = new HashSet<>();

    public PasswordPolicy(AppProperties props) {
        this.min = props.auth().passwordMinLength();
        this.max = props.auth().passwordMaxLength();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new ClassPathResource("common-passwords.txt").getInputStream(), StandardCharsets.UTF_8))) {
            r.lines().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#"))
                    .forEach(l -> common.add(l.toLowerCase(Locale.ROOT)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return código de error si la contraseña no es válida. */
    public Optional<String> violation(String password) {
        if (password == null) return Optional.of("password_too_short");
        int length = password.codePointCount(0, password.length());
        if (length < min) return Optional.of("password_too_short");
        if (length > max) return Optional.of("password_too_long");
        if (common.contains(password.toLowerCase(Locale.ROOT))) return Optional.of("password_too_common");
        return Optional.empty();
    }
}
