package com.example.AutoSosBack.service;

import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").withZone(ZoneId.systemDefault());

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.alert.from-email:}")
    private String fromEmail;

    @Value("${app.alert.fallback-email:}")
    private String fallbackEmail;

    @Value("${app.alert.cc-email:}")
    private String ccEmail;

    @Autowired
    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    EmailService(JavaMailSender mailSender) {
        this.mailSenderProvider = new ObjectProvider<>() {
            @Override
            public JavaMailSender getObject() {
                return mailSender;
            }

            @Override
            public JavaMailSender getObject(Object... args) {
                return mailSender;
            }

            @Override
            public JavaMailSender getIfAvailable() {
                return mailSender;
            }

            @Override
            public JavaMailSender getIfUnique() {
                return mailSender;
            }
        };
    }

    public NotificationResult sendHospitalAlert(HospitalAlertDTO alert) {
        String hospitalEmail = alert.getHospitalEmail();
        boolean hasHospitalEmail = hospitalEmail != null && !hospitalEmail.isBlank();
        boolean hasFallbackEmail = fallbackEmail != null && !fallbackEmail.isBlank();

        if (!hasHospitalEmail && !hasFallbackEmail) {
            alert.setEmailSentTo(null);
            alert.setUsedFallbackEmail(false);
            return new NotificationResult(
                    false,
                    "NO_HOSPITAL_EMAIL",
                    null,
                    false,
                    "No email address found for nearest hospital and ALERT_FALLBACK_EMAIL is not configured."
            );
        }

        String recipient = hasHospitalEmail ? hospitalEmail.trim() : fallbackEmail.trim();
        boolean usedFallback = !hasHospitalEmail;
        alert.setEmailSentTo(recipient);
        alert.setUsedFallbackEmail(usedFallback);

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        String effectiveFrom = (fromEmail != null && !fromEmail.isBlank()) ? fromEmail.trim() : safeTrim(mailUsername);

        if (mailSender == null
                || isBlank(mailUsername)
                || isBlank(mailPassword)
                || isBlank(effectiveFrom)) {
            return new NotificationResult(
                    false,
                    "SMTP_NOT_CONFIGURED",
                    recipient,
                    usedFallback,
                    "SMTP mail credentials (MAIL_USERNAME and MAIL_PASSWORD) are not configured on the backend."
            );
        }

        CrashEvent crash = alert.getCrash();
        double lat = crash.getLatitude();
        double lon = crash.getLongitude();

        StringBuilder body = new StringBuilder();
        body.append("THIS IS A STUDENT TESTING HIS APP\n");
        body.append("=================================\n\n");
        body.append("This notification was generated for academic project testing.\n\n");

        if (usedFallback) {
            body.append("[NOTE] No public email was found for the nearest hospital; sent to configured fallback contact.\n\n");
        }

        body.append("Incident Location:\n");
        body.append("- Coordinates: ").append(lat).append(", ").append(lon).append("\n");
        body.append("- Google Maps: https://www.google.com/maps?q=").append(lat).append(",").append(lon).append("\n");
        if (!isBlank(crash.getVehicleId())) {
            body.append("- Vehicle ID: ").append(crash.getVehicleId()).append("\n");
        }
        if (crash.getSpeed() > 0) {
            body.append("- Speed at Impact: ").append(crash.getSpeed()).append(" km/h\n");
        }
        if (crash.getTimestamp() > 0) {
            body.append("- Timestamp: ").append(TIME_FORMATTER.format(Instant.ofEpochMilli(crash.getTimestamp()))).append("\n");
        }
        body.append("\n");

        body.append("Nearest Hospital:\n");
        body.append("- Name: ").append(alert.getHospitalName()).append("\n");
        if (!isBlank(alert.getHospitalAddress())) {
            body.append("- Address: ").append(alert.getHospitalAddress()).append("\n");
        }
        body.append("- Distance: ").append(String.format("%.2f", alert.getDistanceKm())).append(" km\n");
        if (!isBlank(alert.getHospitalPhone())) {
            body.append("- Phone: ").append(alert.getHospitalPhone()).append("\n");
        }
        if (!isBlank(alert.getHospitalWebsite())) {
            body.append("- Website: ").append(alert.getHospitalWebsite()).append("\n");
        }
        if (hasHospitalEmail) {
            body.append("- Hospital Email: ").append(hospitalEmail).append("\n");
        }
        body.append("\n");

        body.append("Patient / Passenger Information:\n");
        List<UserProfile> passengers = alert.getPassengers();
        if (passengers == null || passengers.isEmpty()) {
            body.append("- No passenger profile records provided.\n");
        } else {
            int idx = 1;
            for (UserProfile u : passengers) {
                body.append(idx++).append(". Name: ").append(valueOrNA(u.getName())).append("\n");
                body.append("   Blood Group: ").append(valueOrNA(u.getBloodGroup())).append("\n");
                body.append("   Emergency Contact: ").append(valueOrNA(u.getEmergencyContact())).append("\n");
                body.append("   Medical Conditions: ").append(valueOrNA(u.getMedicalConditions())).append("\n");
                body.append("   Allergies: ").append(valueOrNA(u.getAllergies())).append("\n");
                if (!isBlank(u.getVehicleId())) {
                    body.append("   Vehicle ID: ").append(u.getVehicleId()).append("\n");
                }
            }
        }

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(effectiveFrom);
        mail.setTo(recipient);
        if (!isBlank(ccEmail) && !ccEmail.trim().equalsIgnoreCase(recipient)) {
            mail.setCc(ccEmail.trim());
        }
        mail.setSubject("this is a student testing his app");
        mail.setText(body.toString());

        try {
            mailSender.send(mail);
            String status = usedFallback ? "SENT_TO_FALLBACK" : "SENT_TO_HOSPITAL";
            log.info("Emergency alert email sent ({}) to {}", status, recipient);
            return new NotificationResult(true, status, recipient, usedFallback, null);
        } catch (Exception ex) {
            log.error("Failed to send emergency email to {}: {}", recipient, ex.getMessage(), ex);
            return new NotificationResult(
                    false,
                    "SEND_FAILED",
                    recipient,
                    usedFallback,
                    "Failed to send email: " + ex.getMessage()
            );
        }
    }

    private String valueOrNA(String value) {
        return isBlank(value) ? "N/A" : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    public record NotificationResult(
            boolean sent,
            String status,
            String recipient,
            boolean usedFallback,
            String error
    ) {
    }
}
