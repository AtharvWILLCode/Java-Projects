package com.example.IronWall.Controller;


import com.example.IronWall.Entities.Request;
import com.example.IronWall.Entities.UserAccount;
import com.example.IronWall.Service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/rejected")
    public List<UserAccount> getRejectedUsers() {
        return userService.getRejectedUsers();
    }

    @GetMapping("/active")
    public List<UserAccount> getActiveUsers() {
        return userService.getActiveUsers();
    }

    @GetMapping("/pending")
    public List<UserAccount> getPendingUsers() {
        return userService.getPendingUsers();
    }

    @GetMapping("/blocked")
    public List<UserAccount> getBlockedUsers() {
        return userService.getBlockedUsers();
    }

    @PostMapping
    public UserAccount createUser(@RequestBody UserAccount user) {
        return userService.save(user);
    }

    @GetMapping("/all")
    public List<UserAccount> getAllUsers() {
        return userService.getAllUsers();
    }

    @PutMapping("/block/{email}")
    public UserAccount blockUser(@PathVariable String email) {
        return  userService.blockUser(email);
    }

    @PutMapping("/restore/{email}")
    public UserAccount restoreUser(@PathVariable String email) {
        return  userService.restoreUser(email);
    }

    @PutMapping("/reject/{email}")
    public void rejectUser(@PathVariable String email) {
        userService.removeUser(email);
    }

}
