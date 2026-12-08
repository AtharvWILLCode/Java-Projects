package com.example.AutoSosBack.model;

import lombok.Data;

@Data
public class CrashEvent {

    private String id;
    private String vehicleId;
    private double latitude;
    private double longitude;
    private double speed;
    private long timestamp;
}
