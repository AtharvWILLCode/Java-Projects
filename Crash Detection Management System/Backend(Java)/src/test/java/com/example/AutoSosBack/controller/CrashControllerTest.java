package com.example.AutoSosBack.controller;

import com.example.AutoSosBack.dto.CrashWithUserDTO;
import com.example.AutoSosBack.dto.EmergencyResponseDTO;
import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import com.example.AutoSosBack.service.CrashService;
import com.example.AutoSosBack.service.EmailService;
import com.example.AutoSosBack.service.HospitalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CrashControllerTest {

    private HospitalService hospitalService;
    private EmailService emailService;
    private CrashController controller;

    @BeforeEach
    void setUp() {
        hospitalService = mock(HospitalService.class);
        emailService = mock(EmailService.class);
        CrashService crashService = new CrashService(hospitalService, emailService);
        controller = new CrashController(crashService);
    }

    @Test
    void processesCrashWithRoomUserWithoutPersistence() throws Exception {
        CrashEvent crash = new CrashEvent();
        crash.setVehicleId("veh-1");
        crash.setLatitude(18.5204);
        crash.setLongitude(73.8567);
        crash.setSpeed(72.0);
        crash.setTimestamp(1730000000000L);

        UserProfile user = new UserProfile();
        user.setVehicleId("veh-1");
        user.setName("Atharv Zade");
        user.setBloodGroup("O+");
        user.setEmergencyContact("9892117929");
        user.setMedicalConditions("None");
        user.setAllergies("None");

        HospitalAlertDTO alert = new HospitalAlertDTO(
                "Sancheti Hospital",
                "Shivajinagar, Pune",
                1.1,
                "020-25533333",
                "info@sanchetihospital.org",
                crash,
                List.of(user)
        );

        when(hospitalService.findNearestHospital(crash, List.of(user))).thenReturn(alert);
        when(emailService.sendHospitalAlert(alert))
                .thenReturn(new EmailService.NotificationResult(true, "SENT_TO_HOSPITAL", "info@sanchetihospital.org", false, null));

        ResponseEntity<EmergencyResponseDTO> response = controller.receiveCrash(new CrashWithUserDTO(crash, user));

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertTrue(response.getBody().isHospitalFound());
        assertTrue(response.getBody().isNotificationSent());
        assertEquals("Sancheti Hospital", response.getBody().getHospital().getName());
        assertEquals("info@sanchetihospital.org", response.getBody().getEmailSentTo());
    }

    @Test
    void returnsBadRequestWhenCrashPayloadMissing() {
        ResponseEntity<EmergencyResponseDTO> response = controller.receiveCrash(new CrashWithUserDTO());

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isSuccess());
        assertEquals("INVALID_REQUEST", response.getBody().getNotificationStatus());
    }
}
