package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.appfitness.identity.AuthenticationService;
import jakarta.servlet.http.Cookie;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Carrera entre un inicio de sesión y una recuperación de contraseña (CA-05). Se fuerza el orden peligroso de forma
 * determinista: la contraseña antigua ya se comprobó, la recuperación termina y cierra las sesiones, y solo después se
 * crea la sesión del inicio de sesión. Esa sesión no debe servir.
 */
class SessionRaceTest extends IntegrationTest {
    static final String EMAIL = "carrera@example.test";
    static final String NEW_PASSWORD = "contrasena-tras-la-carrera-1"; // gitleaks:allow (contraseña ficticia de prueba)

    @MockitoSpyBean AuthenticationService authentication;

    @Test @DisplayName("CA-05 una sesión creada después de que la recuperación revocara las sesiones queda invalidada")
    void loginRacingWithRecovery() throws Exception {
        activeAccount(EMAIL);
        post("/api/v1/auth/password-recoveries", "{\"email\":\"" + EMAIL + "\"}");
        String recovery = lastToken(1);
        AtomicBoolean injected = new AtomicBoolean();
        doAnswer(inv -> {
            Object result = inv.callRealMethod(); // la contraseña antigua ya fue aceptada
            if (injected.compareAndSet(false, true)) {
                MvcResult r = post("/api/v1/auth/password-recoveries/confirmations",
                        "{\"token\":\"" + recovery + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}");
                assertThat(r.getResponse().getStatus()).isEqualTo(204);
            }
            return result;
        }).when(authentication).authenticate(any(), any(), any());

        MvcResult raced = login(EMAIL, PASSWORD);
        assertThat(injected).isTrue();
        Cookie session = raced.getResponse().getCookie("SESSION");
        assertThat(session).isNotNull();
        assertThat(mvc.perform(get("/api/v1/me").cookie(session)).andReturn().getResponse().getStatus())
                .as("la sesión obtenida con la contraseña antigua no debe sobrevivir a la recuperación").isEqualTo(401);

        // Después, todo funciona con la contraseña nueva y no con la antigua.
        org.mockito.Mockito.reset(authentication);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        Cookie fresh = login(EMAIL, NEW_PASSWORD).getResponse().getCookie("SESSION");
        assertThat(mvc.perform(get("/api/v1/me").cookie(fresh)).andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("recifrar la contraseña al iniciar sesión no invalida la sesión recién creada")
    void rehashDoesNotRevoke() throws Exception {
        activeAccount(EMAIL);
        String bcrypt = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(PASSWORD);
        admin.update("UPDATE credential SET password_hash = ?", "{bcrypt}" + bcrypt);
        Cookie s = login(EMAIL, PASSWORD).getResponse().getCookie("SESSION");
        assertThat(admin.queryForObject("SELECT password_hash FROM credential", String.class)).startsWith("{argon2id}");
        assertThat(mvc.perform(get("/api/v1/me").cookie(s)).andReturn().getResponse().getStatus()).isEqualTo(200);
    }
}
