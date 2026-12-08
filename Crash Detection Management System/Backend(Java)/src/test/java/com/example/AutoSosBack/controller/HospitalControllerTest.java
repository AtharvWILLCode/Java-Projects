package com.example.AutoSosBack.controller;

import com.example.AutoSosBack.dto.EmergencyResponseDTO;
import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.dto.HospitalAlertRequestDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import com.example.AutoSosBack.service.CrashService;
import com.example.AutoSosBack.service.EmailService;
import com.example.AutoSosBack.service.HospitalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class HospitalControllerTest {

    private HospitalService hospitalService;
    private EmailService emailService;
    private HospitalController controller;

    @BeforeEach
    void setUp() {
        hospitalService = mock(HospitalService.class);
        emailService = mock(EmailService.class);
        CrashService crashService = new CrashService(hospitalService, emailService);
        controller = new HospitalController(hospitalService, crashService);
    }

    @Test
    void alertsNearestHospitalUsingInlineUser() throws Exception {
        UserProfile user = new UserProfile();
        user.setName("Rohan Verma");
        user.setBloodGroup("B+");
        user.setEmergencyContact("+91-9988776655");

        HospitalAlertDTO expectedAlert = new HospitalAlertDTO(
                "Apollo Hospital",
                "Main Road",
                2.1,
                "102",
                "er@apollo.org",
                new CrashEvent(),
                List.of(user)
        );
        when(hospitalService.findNearestHospital(any(CrashEvent.class), eq(List.of(user))))
                .thenReturn(expectedAlert);
        when(emailService.sendHospitalAlert(expectedAlert))
                .thenReturn(new EmailService.NotificationResult(true, "SENT_TO_HOSPITAL", "er@apollo.org", false, null));

        HospitalAlertRequestDTO req = new HospitalAlertRequestDTO();
        req.setLatitude(18.5204);
        req.setLongitude(73.8567);
        req.setUser(user);

        ResponseEntity<EmergencyResponseDTO> response = controller.alertNearestHospital(req);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertTrue(response.getBody().isHospitalFound());
        assertTrue(response.getBody().isNotificationSent());
        assertEquals("Apollo Hospital", response.getBody().getHospital().getName());
        assertEquals("SENT_TO_HOSPITAL", response.getBody().getNotificationStatus());
    }

    @Test
    void rejectsInvalidCoordinates() {
        HospitalAlertRequestDTO req = new HospitalAlertRequestDTO();
        req.setLatitude(120.0);
        req.setLongitude(73.8567);

        assertThrows(ResponseStatusException.class, () -> controller.alertNearestHospital(req));
    }
}
