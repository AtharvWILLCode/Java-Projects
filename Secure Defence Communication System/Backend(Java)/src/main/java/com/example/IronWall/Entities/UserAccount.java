package com.example.IronWall.Entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
@Document(collection = "users")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserAccount {
    @Id
    private String id;
    private String username;
    private String email;
    private String role;       // USER, ADMIN
    private String password;
    private String totpSecret; // OTP secret
    private boolean enabled;   // after OTP verify
    private String status;     // ACTIVE, INACTIVE, SUSPENDED

    private String photoId;    // 🔑 stores GridFS file ID
}

