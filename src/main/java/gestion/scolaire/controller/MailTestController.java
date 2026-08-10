package gestion.scolaire.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import gestion.scolaire.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Endpoint de diagnostic reserve a l'ADMIN : permet de verifier que la
 * configuration SMTP (spring.mail.*) fonctionne reellement, sans passer par
 * une creation de compte (qui avale silencieusement les erreurs de mail pour
 * ne pas bloquer la creation).
 */
@RestController
@RequestMapping("/api/mail-test")
@Tag(name = "Diagnostic mail", description = "Verification de la configuration SMTP")
public class MailTestController {

    @Autowired
    private EmailService emailService;

    @Operation(summary = "Envoyer un email de test pour verifier la configuration SMTP")
    @PostMapping
    public ResponseEntity<Map<String, Object>> tester(@RequestParam String to) {
        try {
            emailService.envoyerEmailOuLeverException(
                    to,
                    "Test SMTP - Lyuni-Gest",
                    "<p>Ceci est un email de test envoye depuis /api/mail-test.</p>");
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Email envoye avec succes à " + to
            ));
        } catch (Exception e) {
            Throwable reelle = e.getCause() != null ? e.getCause() : e;
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                    "success", false,
                    "erreur", reelle.getClass().getSimpleName(),
                    "message", String.valueOf(reelle.getMessage())
            ));
        }
    }
}
