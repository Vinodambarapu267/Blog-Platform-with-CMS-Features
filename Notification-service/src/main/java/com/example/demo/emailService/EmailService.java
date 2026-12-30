package com.example.demo.emailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {
	private static final Logger log = LoggerFactory.getLogger(EmailService.class);

	private final JavaMailSender mailSender;
	private final String fromEmail;

	public EmailService(JavaMailSender mailSender, @Value("${spring.mail.username:noreply@localhost}") String fromEmail) {
		this.mailSender = mailSender;
		this.fromEmail = fromEmail;
	}

	@Async("mailExecutor")
	public void sendEmail(String toEmail, String subject, String body) {
		dispatchMail(toEmail, subject, body);
	}

	@Async("mailExecutor")
	public void sendPostPublishedMail(String toEmail, String subject, String body) {
		dispatchMail(toEmail, subject, body);
	}

	private void dispatchMail(String toEmail, String subject, String body) {
		if (toEmail == null || toEmail.isBlank()) {
			return;
		}
		MimeMessage message = mailSender.createMimeMessage();
		try {
			MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
			helper.setFrom(fromEmail);
			helper.setTo(toEmail);
			helper.setSubject(subject);
			helper.setText(body);
			mailSender.send(message);
		} catch (MessagingException | MailException e) {
			log.error("Failed to send email to {} with subject '{}': {}", toEmail, subject, e.getMessage());
		}
	}
}
