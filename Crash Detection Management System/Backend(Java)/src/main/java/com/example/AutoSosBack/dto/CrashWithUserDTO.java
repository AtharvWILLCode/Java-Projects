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
public class CrashWithUserDTO {

    private CrashEvent crash;
    private UserProfile user;
    private List<UserProfile> passengers;

    public CrashWithUserDTO(CrashEvent crash, UserProfile user) {
        this.crash = crash;
        this.user = user;
    }
}
