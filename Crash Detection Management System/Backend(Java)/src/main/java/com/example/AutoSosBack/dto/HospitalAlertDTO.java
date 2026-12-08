package com.example.AutoSosBack.dto;

import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class HospitalAlertDTO {

    private String hospitalName;
    private String hospitalAddress;
    private double distanceKm;
    private String hospitalPhone;
    private String hospitalEmail;
    private String hospitalWebsite;
    private double hospitalLatitude;
    private double hospitalLongitude;
    private String emailSentTo;
    private boolean usedFallbackEmail;
    private CrashEvent crash;
    private List<UserProfile> passengers;

    public HospitalAlertDTO(String hospitalName,
                            String hospitalAddress,
                            double distanceKm,
                            String hospitalPhone,
                            String hospitalEmail,
                            CrashEvent crash,
                            List<UserProfile> passengers) {
        this.hospitalName = hospitalName;
        this.hospitalAddress = hospitalAddress;
        this.distanceKm = distanceKm;
        this.hospitalPhone = hospitalPhone;
        this.hospitalEmail = hospitalEmail;
        this.crash = crash;
        this.passengers = passengers;
    }

    public HospitalAlertDTO(String hospitalName,
                            String hospitalAddress,
                            double distanceKm,
                            String hospitalPhone,
                            String hospitalEmail,
                            String hospitalWebsite,
                            double hospitalLatitude,
                            double hospitalLongitude,
                            CrashEvent crash,
                            List<UserProfile> passengers) {
        this(hospitalName, hospitalAddress, distanceKm, hospitalPhone, hospitalEmail, crash, passengers);
        this.hospitalWebsite = hospitalWebsite;
        this.hospitalLatitude = hospitalLatitude;
        this.hospitalLongitude = hospitalLongitude;
    }
}
