package com.example.AutoSosBack.dto;

import com.example.AutoSosBack.model.UserProfile;
import lombok.Data;

import java.util.List;

@Data
public class HospitalAlertRequestDTO {

    private Double latitude;
    private Double longitude;
    private Double speed;
    private Long timestamp;
    private String vehicleId;
    private UserProfile user;
    private List<UserProfile> users;
}
