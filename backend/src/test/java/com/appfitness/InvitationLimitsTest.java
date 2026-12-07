package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/** Los límites de invitaciones son configurables (D-032 PR-20.13) y no dependen de si el invitado tiene cuenta. */
@TestPropertySource(properties = {"af.invitations.max-pending=3", "af.invitations.daily-limit=4", "af.invitations.resend-cooldown=1m"})
class InvitationLimitsTest extends IntegrationTest {

    private MvcResult tryInvite(Persona p, String email) throws Exception {
        return postAs(p, "/api/v1/teacher/invitations", "{\"email\":\"" + email + "\"}");
    }

    @Test @DisplayName("INV-05 límites configurables por profesor: pendientes y envíos diarios; el rechazo es idéntico exista o no la cuenta")
    void limits() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona other = teacher("otro@example.test", "Profe Dos");
        teacher("conocida@example.test", "Conocida");
        String a = invite(prof, "a@example.test");
        invite(prof, "b@example.test");
        invite(prof, "c@example.test");

        // Límite de pendientes (3): el cuarto se rechaza igual para un correo con cuenta y otro sin cuenta.
        MvcResult noAccount = tryInvite(prof, "d@example.test");
        MvcResult withAccount = tryInvite(prof, "conocida@example.test");
        assertThat(noAccount.getResponse().getStatus()).isEqualTo(429).isEqualTo(withAccount.getResponse().getStatus());
        assertThat(normalized(noAccount)).isEqualTo(normalized(withAccount));
        assertThat(noAccount.getResponse().getContentAsString()).contains("invitation_limit_reached").doesNotContain("pending").doesNotContain("account");
        // El límite es por profesor: otro profesor no se ve afectado.
        assertThat(tryInvite(other, "d@example.test").getResponse().getStatus()).isEqualTo(201);

        // Cancelar libera un cupo de pendientes, pero el envío ya cuenta para el límite diario (4).
        postAs(prof, "/api/v1/teacher/invitations/" + a + "/cancellation", "{}");
        assertThat(tryInvite(prof, "d@example.test").getResponse().getStatus()).isEqualTo(201); // envío 4
        postAs(prof, "/api/v1/teacher/invitations/" + a + "/cancellation", "{}");
        MvcResult daily = tryInvite(prof, "e@example.test");
        assertThat(daily.getResponse().getStatus()).as("límite diario de envíos").isEqualTo(429);
        assertThat(daily.getResponse().getContentAsString()).contains("invitation_limit_reached");

        // Pasadas 24 horas el contador diario se libera. Las pendientes siguen contando mientras no venzan ni se cancelen.
        clock.advance(Duration.ofHours(25));
        assertThat(tryInvite(prof, "e@example.test").getResponse().getStatus()).as("3 pendientes siguen ocupando cupo").isEqualTo(429);
        MvcResult list = getAs(prof, "/api/v1/teacher/invitations");
        String bId = com.jayway.jsonpath.JsonPath.<java.util.List<String>>read(list.getResponse().getContentAsString(), "$[?(@.email=='b@example.test')].id").get(0);
        postAs(prof, "/api/v1/teacher/invitations/" + bId + "/cancellation", "{}");
        assertThat(tryInvite(prof, "e@example.test").getResponse().getStatus()).isEqualTo(201);
    }

    @Test @DisplayName("el intervalo mínimo de reenvío es configurable y no depende de la cuenta del invitado")
    void resendCooldown() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        teacher("conocida@example.test", "Conocida");
        invite(prof, "conocida@example.test");
        invite(prof, "desconocida@example.test");
        MvcResult known = tryInvite(prof, "conocida@example.test");
        MvcResult unknown = tryInvite(prof, "desconocida@example.test");
        assertThat(known.getResponse().getStatus()).isEqualTo(429).isEqualTo(unknown.getResponse().getStatus());
        assertThat(normalized(known)).isEqualTo(normalized(unknown));
        clock.advance(Duration.ofSeconds(61));
        assertThat(tryInvite(prof, "conocida@example.test").getResponse().getStatus()).isEqualTo(201);
    }
}
