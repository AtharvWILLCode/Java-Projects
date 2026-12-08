package com.example.AutoSosBack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyResponseDTO {

    private boolean success;
    private String message;
    private boolean hospitalFound;
    private HospitalInfoDTO hospital;
    private boolean notificationSent;
    private String notificationStatus;
    private String emailSentTo;
    private boolean usedFallbackEmail;
    private String error;
}
