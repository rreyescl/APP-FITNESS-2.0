package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** ENV-07: tras recorrer los flujos, los registros no contienen contraseñas, tokens, secretos de la base ni correos. */
@ExtendWith(OutputCaptureExtension.class)
class LogHygieneTest extends IntegrationTest {

    @Test @DisplayName("ENV-07 los registros no contienen secretos ni datos privados")
    void logsAreClean(CapturedOutput output) throws Exception {
        Persona prof = teacher("higiene@example.test", "Profe Higiene");
        Linked l = newStudent(prof, "alumno-higiene@example.test", "Alumno Higiene");
        String invitationToken = findInvitationToken("alumno-higiene@example.test").orElseThrow();
        login("higiene@example.test", "contrasena-equivocada-1");
        post("/api/v1/auth/password-recoveries", "{\"email\":\"higiene@example.test\"}");
        String recovery = lastToken(1);
        post("/api/v1/auth/password-recoveries/confirmations", "{\"token\":\"" + recovery + "\",\"newPassword\":\"contrasena-recuperada-77\"}");
        post("/api/v1/auth/email-verifications", "{\"token\":\"inventado\"}");
        postAs(prof, "/api/v1/teacher/students/" + l.linkId() + "/termination", "{}");
        awaitMailIdle();

        String log = output.getAll();
        List<String> secrets = List.of(PASSWORD, "contrasena-equivocada-1", "contrasena-recuperada-77", invitationToken, recovery, // gitleaks:allow (contraseñas ficticias de prueba)
                TestSupport.env("AF_DB_APP_PASSWORD"), TestSupport.env("AF_DB_MIGRATOR_PASSWORD"));
        for (String s : secrets) assertThat(log).as("el registro no debe contener un secreto").doesNotContain(s);
        assertThat(log).doesNotContain("higiene@example.test").doesNotContain("alumno-higiene@example.test");
    }
}
