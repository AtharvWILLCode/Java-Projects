package com.example.AutoSosBack.model;

import lombok.Data;

@Data
public class UserProfile {

    private String id;
    private String vehicleId;
    private String name;
    private String bloodGroup;
    private String medicalConditions;
    private String allergies;
    private String emergencyContact;
}
