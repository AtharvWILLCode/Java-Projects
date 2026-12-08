package com.example.AutoSosBack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HospitalInfoDTO {

    private String name;
    private String address;
    private double distanceKm;
    private String phone;
    private String email;
    private String website;
    private double latitude;
    private double longitude;

    public static HospitalInfoDTO fromAlert(HospitalAlertDTO alert) {
        if (alert == null) return null;
        return new HospitalInfoDTO(
                alert.getHospitalName(),
                alert.getHospitalAddress(),
                alert.getDistanceKm(),
                alert.getHospitalPhone(),
                alert.getHospitalEmail(),
                alert.getHospitalWebsite(),
                alert.getHospitalLatitude(),
                alert.getHospitalLongitude()
        );
    }
}
