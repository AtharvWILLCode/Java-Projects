package com.example.AutoSosBack.controller;

import com.example.AutoSosBack.dto.CrashWithUserDTO;
import com.example.AutoSosBack.dto.EmergencyResponseDTO;
import com.example.AutoSosBack.service.CrashService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/crash")
public class CrashController {

    private final CrashService service;

    public CrashController(CrashService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EmergencyResponseDTO> receiveCrash(
            @RequestBody CrashWithUserDTO request
    ) {
        EmergencyResponseDTO response = service.handleCrash(request);
        if ("INVALID_REQUEST".equals(response.getNotificationStatus())) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }
}
