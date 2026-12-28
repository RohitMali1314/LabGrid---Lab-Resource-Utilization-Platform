package com.project.Lab.Resource.Utilization.Platform.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender sender;
    private final boolean enabled;
    public EmailService(JavaMailSender sender, @Value("${labgrid.email.enabled:false}") boolean enabled) {
        this.sender = sender; this.enabled = enabled;
    }
    // Notification failure must not invalidate a completed booking.
    public boolean sendEmail(String to, String subject, String body) {
        if (!enabled || to == null || to.isBlank()) return false;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to); message.setSubject(subject); message.setText(body);
            sender.send(message); return true;
        } catch (RuntimeException ex) {
            log.warn("Email delivery failed");
            return false;
        }
    }
}
