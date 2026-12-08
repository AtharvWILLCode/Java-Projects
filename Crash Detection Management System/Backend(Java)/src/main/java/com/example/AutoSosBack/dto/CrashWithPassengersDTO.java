package com.example.AutoSosBack.dto;

import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrashWithPassengersDTO {

    private CrashEvent crash;
    private List<UserProfile> passengers;
    private String hospitalName;
    private String hospitalAddress;
    private Double distanceKm;
    private String hospitalPhone;
    private String hospitalEmail;
    private String emailSentTo;
    private Boolean usedFallbackEmail;

    public CrashWithPassengersDTO(CrashEvent crash, List<UserProfile> passengers) {
        this.crash = crash;
        this.passengers = passengers;
    }
}
