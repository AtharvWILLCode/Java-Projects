package com.example.IronWall.Controller;

import com.example.IronWall.DTOClasses.*;
import com.example.IronWall.Service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping(value = "/register", consumes = {"multipart/form-data"})
    public ResponseEntity<RegisterResponse> register(
            @RequestPart("user") RegisterRequest req,
            @RequestPart("photo") MultipartFile photo) {

        var result = authService.register(req, photo);

        RegisterResponse response = new RegisterResponse(
                "User registered successfully. Scan the QR in Google Authenticator.",
                result.getSecret(),
                result.getQrUrl()
        );

        return ResponseEntity.ok(response);
    }



    @PostMapping("/verify-otp")
    public ResponseEntity<String> verifyOtp(@RequestBody OtpVerifyRequest req) {
        boolean ok = authService.verifyOtp(req);
        return ok ? ResponseEntity.ok("OTP verified. Account activated.")
                : ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid OTP");
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }
}

