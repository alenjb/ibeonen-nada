package com.ibeonennada.nada.notification;

import com.ibeonennada.nada.user.User;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailSender implements NotificationSender {
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String host;
    private final String from;

    public EmailSender(ObjectProvider<JavaMailSender> mailSender,
                       @Value("${MAIL_HOST:}") String host,
                       @Value("${MAIL_USERNAME:}") String username,
                       @Value("${MAIL_FROM:}") String from) {
        this.mailSender = mailSender;
        this.host = host;
        this.from = from.isBlank() ? username : from;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    /** 메일 서버가 설정되어 있는지 */
    public boolean isAvailable() {
        return !host.isBlank() && !from.isBlank();
    }

    @Override
    public boolean canSend(User user) {
        return isAvailable() && user.getEmail() != null;
    }

    @Override
    public void send(User user, DrawMessage message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(user.getEmail());
        mail.setSubject("[이번엔 나다] " + message.title());
        mail.setText(message.detail());
        mailSender.getObject().send(mail);
    }
}
