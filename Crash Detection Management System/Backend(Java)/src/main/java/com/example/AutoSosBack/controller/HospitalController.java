package com.example.AutoSosBack.controller;

import com.example.AutoSosBack.dto.EmergencyResponseDTO;
import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.dto.HospitalAlertRequestDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import com.example.AutoSosBack.service.CrashService;
import com.example.AutoSosBack.service.HospitalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/hospitals")
public class HospitalController {

    private final HospitalService hospitalService;
    private final CrashService crashService;

    public HospitalController(HospitalService hospitalService, CrashService crashService) {
        this.hospitalService = hospitalService;
        this.crashService = crashService;
    }

    @GetMapping("/nearest")
    public ResponseEntity<HospitalAlertDTO> findNearestHospital(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon
    ) throws Exception {
        double resolvedLat = resolveCoordinate(latitude, lat, -90, 90, "latitude");
        double resolvedLon = resolveCoordinate(longitude, lon, -180, 180, "longitude");
        return ResponseEntity.ok(hospitalService.findNearestHospital(resolvedLat, resolvedLon));
    }

    @PostMapping("/alert")
    public ResponseEntity<EmergencyResponseDTO> alertNearestHospital(
            @RequestBody HospitalAlertRequestDTO request
    ) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        double lat = validateCoordinate(request.getLatitude(), -90, 90, "latitude");
        double lon = validateCoordinate(request.getLongitude(), -180, 180, "longitude");

        List<UserProfile> passengers = resolvePassengers(request);

        CrashEvent locationEvent = new CrashEvent();
        locationEvent.setLatitude(lat);
        locationEvent.setLongitude(lon);
        locationEvent.setVehicleId(request.getVehicleId());
        locationEvent.setSpeed(request.getSpeed() != null ? request.getSpeed() : 0.0);
        locationEvent.setTimestamp(request.getTimestamp() != null ? request.getTimestamp() : System.currentTimeMillis());

        return ResponseEntity.ok(crashService.processEmergency(locationEvent, passengers));
    }

    private List<UserProfile> resolvePassengers(HospitalAlertRequestDTO request) {
        List<UserProfile> passengers = new ArrayList<>();
        if (request.getUsers() != null) {
            for (UserProfile u : request.getUsers()) {
                if (u != null) passengers.add(u);
            }
        }
        if (request.getUser() != null) {
            passengers.add(request.getUser());
        }
        return passengers;
    }

    private double resolveCoordinate(Double primary, Double alias, double min, double max, String name) {
        Double value = primary != null ? primary : alias;
        return validateCoordinate(value, min, max, name);
    }

    private double validateCoordinate(Double value, double min, double max, String name) {
        if (value == null || Double.isNaN(value) || value < min || value > max) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid " + name + " between " + min + " and " + max + " is required"
            );
        }
        return value;
    }
}
