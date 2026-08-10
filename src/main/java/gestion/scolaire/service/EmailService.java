package gestion.scolaire.service;

import java.util.Map;

import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender javaMailSender;

     @Value("unigest.univ@gmail.com")
    private String sender;

    // Nouvelle méthode pour envoyer du HTML
    public void envoyerEmailHtml(String to, String sujet, String htmlContent) {
        try {
            envoyerOuLeverException(to, sujet, htmlContent);
        } catch (Exception e) {
            // Ne jamais laisser un echec SMTP (auth, timeout, DNS...) remonter jusqu'a
            // l'appelant : la creation de compte ne doit pas echouer a cause du mail.
            // On logge la cause reelle (et pas seulement le message generique de
            // MailSendException) pour pouvoir diagnostiquer pourquoi l'envoi echoue.
            log.error("Erreur lors de l'envoi de l'email a {} : {}", to, causeReelle(e), e);
        }
    }

    /**
     * Meme envoi, mais qui NE capture PAS l'exception — reservee au controleur
     * de test (/api/mail-test) afin de renvoyer la vraie cause de l'echec
     * (auth SMTP invalide, port bloque, hote injoignable...) au lieu de la
     * seule avaler silencieusement comme le fait envoyerEmailHtml.
     */
    public void envoyerEmailOuLeverException(String to, String sujet, String htmlContent) throws Exception {
        envoyerOuLeverException(to, sujet, htmlContent);
    }

    private void envoyerOuLeverException(String to, String sujet, String htmlContent) throws Exception {
        MimeMessage message = javaMailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(sender);
        helper.setTo(to);
        helper.setSubject(sujet);
        helper.setText(htmlContent, true); // Le 'true' active le mode HTML

        javaMailSender.send(message);
    }

    /**
     * MailSendException masque souvent la vraie cause (ex. javax.mail.AuthenticationFailedException,
     * connexion refusee/port bloque) dans sa map de messages en echec plutot que dans getCause().
     */
    private String causeReelle(Throwable e) {
        if (e instanceof MailSendException mse) {
            Map<Object, Exception> failed = mse.getFailedMessages();
            if (!failed.isEmpty()) {
                Exception reelle = failed.values().iterator().next();
                return reelle.getClass().getSimpleName() + ": " + reelle.getMessage();
            }
        }
        Throwable cause = e.getCause();
        if (cause != null) {
            return cause.getClass().getSimpleName() + ": " + cause.getMessage();
        }
        return e.getMessage();
    }
}