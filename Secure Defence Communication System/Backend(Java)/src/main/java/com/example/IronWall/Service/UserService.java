package com.example.IronWall.Service;

import com.example.IronWall.Entities.LogEntry;
import com.example.IronWall.Entities.UserAccount;
import com.example.IronWall.Repository.LogRepository;
import com.example.IronWall.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
@Service
public class UserService {
    private final UserRepository userRepository;
    @Autowired
    private LogService logService;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    public List<UserAccount>  getActiveUsers() {
        return userRepository.findAllByStatus("ACTIVE");
    }
    public List<UserAccount>  getRejectedUsers() {
        return userRepository.findAllByStatus("REJECTED");
    }
    public List<UserAccount>  getPendingUsers() {
        return userRepository.findAllByStatus("PENDING");
    }
    public UserAccount save(UserAccount userAccount) {
        return userRepository.save(userAccount);
    }
    public List<UserAccount> getBlockedUsers() {
        return userRepository.findAllByStatus("BLOCKED");
    }

    public List<UserAccount> getAllUsers(){
        return userRepository.findAll();
    }

    public UserAccount blockUser(String email){
        UserAccount user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setStatus("blocked");

        LogEntry logEntry = new LogEntry();
        logEntry.setEmail(email);
        logEntry.setRole(user.getRole());
        logEntry.setTimestamp(LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault()));
        logEntry.setActivityType("BLOCKED_USER");
        logEntry.setStatus("blocked");
        logService.save(logEntry);  // Assuming logService has this method
        return userRepository.save(user);
    }

    public UserAccount restoreUser(String email){
        UserAccount user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setStatus("active");

        LogEntry logEntry = new LogEntry();
        logEntry.setEmail(email);
        logEntry.setRole(user.getRole());
        logEntry.setTimestamp(LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault()));
        logEntry.setActivityType("ACTIVE_USER");
        logEntry.setStatus("active");
        logService.save(logEntry);  // Assuming logService has this method
        return userRepository.save(user);
    }

    public void removeUser(String email){
        userRepository.deleteByEmail(email);
    }

    public void rejectUser(String id){
        userRepository.deleteById(id);
    }

    public UserAccount blockByEmail(String email) {
        UserAccount user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setStatus("blocked");
        return userRepository.save(user);
    }

}
