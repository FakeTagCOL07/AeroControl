package co.edu.uts.aerocontrol.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** Envio de correo por Gmail SMTP. NUNCA lanza excepciones: devuelve false si no se pudo enviar. */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String remitente;

    public CorreoService(ObjectProvider<JavaMailSender> sender,
                         @Value("${spring.mail.username:}") String remitente) {
        this.sender = sender;
        this.remitente = remitente;
    }

    public boolean enviar(String destino, String asunto, String cuerpo) {
        try {
            JavaMailSender mailSender = sender.getIfAvailable();
            if (mailSender == null || remitente == null || remitente.isBlank()) {
                log.warn("Correo NO enviado a {}: faltan MAIL_USERNAME / MAIL_PASSWORD.", destino);
                return false;
            }
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(remitente);
            m.setTo(destino);
            m.setSubject(asunto);
            m.setText(cuerpo);
            mailSender.send(m);
            return true;
        } catch (Exception e) {
            log.warn("Correo NO enviado a {}: {}", destino, e.getMessage());
            return false;
        }
    }
}