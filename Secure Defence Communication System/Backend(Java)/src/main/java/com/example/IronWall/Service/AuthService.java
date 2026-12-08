package com.example.IronWall.Service;


import com.example.IronWall.Config.JwtUtil;
import com.example.IronWall.DTOClasses.*;
import com.example.IronWall.Repository.UserRepository;
import com.example.IronWall.Entities.UserAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final TOTPService totpService;
    private final JwtUtil jwtUtil;
    private final GridFsTemplate gridFsTemplate;   // ✅ Inject GridFS template

    public RegisterResult register(RegisterRequest req, MultipartFile photo) {
        if (userRepo.findByUsername(req.getUsername()).isPresent()) {
            throw new RuntimeException("User exists");
        }

        // 🔹 Save photo to GridFS
        String photoId = null;
        try {
            photoId = gridFsTemplate.store(photo.getInputStream(), photo.getOriginalFilename(), photo.getContentType()).toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save photo", e);
        }

        // 🔹 Generate OTP secret
        String secret = totpService.generateSecret();

        UserAccount user = UserAccount.builder()
                .username(req.getUsername())
                .password(encoder.encode(req.getPin()))
                .role("USER")
                .totpSecret(secret)
                .enabled(false)
                .status("PENDING")
                .photoId(photoId)   // ✅ store photoId
                .build();

        userRepo.save(user);

        String qrUrl = totpService.generateQrUrl(user.getUsername(), secret);
        return new RegisterResult(secret, qrUrl);
    }


    public boolean verifyOtp(OtpVerifyRequest req) {
        UserAccount user = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean ok = totpService.verifyCode(user.getTotpSecret(), req.getOtp());
        if (ok) {
            user.setEnabled(true);
            userRepo.save(user);
        }
        return ok;
    }

    public TokenResponse login(LoginRequest req) {
        UserAccount user = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!encoder.matches(req.getPassword(), user.getPassword()))
            throw new RuntimeException("Invalid credentials");

        if (!user.isEnabled())
            throw new RuntimeException("User not activated via OTP");

        String access = jwtUtil.generateToken(user.getUsername(), user.getRole());
        String refresh = jwtUtil.generateRefreshToken(user.getUsername());

        return new TokenResponse(access, refresh);
    }
    public UserAccount getUser(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

}
