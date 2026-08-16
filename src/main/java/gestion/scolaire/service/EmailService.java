package gestion.scolaire.service;

import jakarta.mail.MessagingException; // Ou javax.mail.MessagingException selon votre version Spring Boot
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class EmailService {
    
    @Autowired 
    private JavaMailSender javaMailSender;
 
     @Value("unigest.univ@gmail.com") 
    private String sender;

    // Nouvelle méthode pour envoyer du HTML
    public void envoyerEmailHtml(String to, String sujet, String htmlContent) {
        try {
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(sender);
            helper.setTo(to);
            helper.setSubject(sujet);
            helper.setText(htmlContent, true); // Le 'true' active le mode HTML

            javaMailSender.send(message);
        } catch (MessagingException | MailException e) {
            // L'envoi du mail est secondaire : une panne SMTP ne doit pas
            // transformer une création de compte réussie en erreur HTTP 500.
            log.warn("Impossible d'envoyer l'email à {} : {}", to, e.getMessage());
        }
    }
}
