package com.example.AutoSosBack.service;

import com.example.AutoSosBack.dto.CrashWithUserDTO;
import com.example.AutoSosBack.dto.EmergencyResponseDTO;
import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.dto.HospitalInfoDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CrashService {

    private static final Logger log = LoggerFactory.getLogger(CrashService.class);

    private final HospitalService hospitalService;
    private final EmailService emailService;

    public CrashService(HospitalService hospitalService, EmailService emailService) {
        this.hospitalService = hospitalService;
        this.emailService = emailService;
    }

    public EmergencyResponseDTO handleCrash(CrashWithUserDTO request) {
        if (request == null || request.getCrash() == null) {
            return new EmergencyResponseDTO(
                    false,
                    "Crash details are required.",
                    false,
                    null,
                    false,
                    "INVALID_REQUEST",
                    null,
                    false,
                    "Missing crash payload"
            );
        }

        CrashEvent crash = request.getCrash();
        List<UserProfile> users = collectUsers(request);

        return processEmergency(crash, users);
    }

    public EmergencyResponseDTO processEmergency(CrashEvent crash, List<UserProfile> users) {
        HospitalAlertDTO alert;
        try {
            alert = hospitalService.findNearestHospital(crash, users);
        } catch (Exception e) {
            log.warn("Nearest hospital lookup failed: {}", e.getMessage());
            return new EmergencyResponseDTO(
                    false,
                    "Could not locate nearest hospital.",
                    false,
                    null,
                    false,
                    "HOSPITAL_NOT_FOUND",
                    null,
                    false,
                    e.getMessage()
            );
        }

        HospitalInfoDTO hospitalInfo = HospitalInfoDTO.fromAlert(alert);
        EmailService.NotificationResult notification = emailService.sendHospitalAlert(alert);

        String message = notification.sent()
                ? (notification.usedFallback()
                    ? "Hospital located; alert sent to fallback email because hospital email was unavailable."
                    : "Hospital located and emergency details sent to hospital.")
                : "Hospital located, but email notification could not be sent.";

        return new EmergencyResponseDTO(
                notification.sent(),
                message,
                true,
                hospitalInfo,
                notification.sent(),
                notification.status(),
                notification.recipient(),
                notification.usedFallback(),
                notification.error()
        );
    }

    private List<UserProfile> collectUsers(CrashWithUserDTO request) {
        List<UserProfile> users = new ArrayList<>();
        if (request.getUser() != null) {
            users.add(request.getUser());
        }
        if (request.getPassengers() != null) {
            for (UserProfile p : request.getPassengers()) {
                if (p != null) {
                    users.add(p);
                }
            }
        }
        return users;
    }
}
