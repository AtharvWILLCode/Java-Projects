package com.example.AutoSosBack.service;

import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    private JavaMailSender mailSender;
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        emailService = new EmailService(mailSender);
        ReflectionTestUtils.setField(emailService, "mailUsername", "sender@example.com");
        ReflectionTestUtils.setField(emailService, "mailPassword", "app-password");
        ReflectionTestUtils.setField(emailService, "fromEmail", "sender@example.com");
        ReflectionTestUtils.setField(emailService, "fallbackEmail", "fallback@example.com");
        ReflectionTestUtils.setField(emailService, "ccEmail", "");
    }

    @Test
    void sendsToHospitalEmailWithFullUserInfo() {
        CrashEvent crash = new CrashEvent();
        crash.setLatitude(18.5204);
        crash.setLongitude(73.8567);
        crash.setSpeed(68.5);
        crash.setVehicleId("VEH-1");

        UserProfile user = new UserProfile();
        user.setName("Aarav Sharma");
        user.setBloodGroup("O+");
        user.setMedicalConditions("Asthma");
        user.setAllergies("Penicillin");
        user.setEmergencyContact("+91-9876543210");
        user.setVehicleId("VEH-1");

        HospitalAlertDTO alert = new HospitalAlertDTO(
                "Ruby Hall Clinic",
                "Sassoon Road, Pune",
                1.42,
                "+91-20-66455100",
                "emergency@rubyhall.com",
                crash,
                List.of(user)
        );

        EmailService.NotificationResult result = emailService.sendHospitalAlert(alert);

        assertTrue(result.sent());
        assertEquals("SENT_TO_HOSPITAL", result.status());
        assertFalse(result.usedFallback());

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertArrayEquals(new String[]{"emergency@rubyhall.com"}, sent.getTo());
        assertEquals("emergency@rubyhall.com", alert.getEmailSentTo());

        String text = sent.getText();
        assertNotNull(text);
        assertTrue(text.contains("Aarav Sharma"));
        assertTrue(text.contains("O+"));
        assertTrue(text.contains("Asthma"));
        assertTrue(text.contains("Penicillin"));
        assertTrue(text.contains("+91-9876543210"));
        assertTrue(text.contains("https://www.google.com/maps?q=18.5204,73.8567"));
    }

    @Test
    void fallsBackToConfiguredEmailWhenHospitalEmailMissing() {
        CrashEvent crash = new CrashEvent();
        crash.setLatitude(18.5204);
        crash.setLongitude(73.8567);

        UserProfile user = new UserProfile();
        user.setName("Priya Nair");
        user.setBloodGroup("A+");

        HospitalAlertDTO alert = new HospitalAlertDTO(
                "Local Hospital",
                "Station Road",
                0.9,
                null,
                null,
                crash,
                List.of(user)
        );

        EmailService.NotificationResult result = emailService.sendHospitalAlert(alert);

        assertTrue(result.sent());
        assertEquals("SENT_TO_FALLBACK", result.status());
        assertTrue(result.usedFallback());

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertArrayEquals(new String[]{"fallback@example.com"}, captor.getValue().getTo());
    }

    @Test
    void returnsNotConfiguredWhenSmtpCredentialsMissing() {
        ReflectionTestUtils.setField(emailService, "mailUsername", "");
        ReflectionTestUtils.setField(emailService, "mailPassword", "");
        ReflectionTestUtils.setField(emailService, "fromEmail", "");

        CrashEvent crash = new CrashEvent();
        crash.setLatitude(18.5204);
        crash.setLongitude(73.8567);

        HospitalAlertDTO alert = new HospitalAlertDTO(
                "Ruby Hall Clinic",
                "Pune",
                1.2,
                null,
                "er@rubyhall.com",
                crash,
                List.of(new UserProfile())
        );

        EmailService.NotificationResult result = emailService.sendHospitalAlert(alert);

        assertFalse(result.sent());
        assertEquals("SMTP_NOT_CONFIGURED", result.status());
        verifyNoInteractions(mailSender);
    }

    @Test
    void returnsNoHospitalEmailWhenNeitherHospitalNorFallbackAvailable() {
        ReflectionTestUtils.setField(emailService, "fallbackEmail", "");

        CrashEvent crash = new CrashEvent();
        crash.setLatitude(18.5204);
        crash.setLongitude(73.8567);

        HospitalAlertDTO alert = new HospitalAlertDTO(
                "Local Hospital",
                "Pune",
                1.2,
                null,
                null,
                crash,
                List.of(new UserProfile())
        );

        EmailService.NotificationResult result = emailService.sendHospitalAlert(alert);

        assertFalse(result.sent());
        assertEquals("NO_HOSPITAL_EMAIL", result.status());
        verifyNoInteractions(mailSender);
    }
}
