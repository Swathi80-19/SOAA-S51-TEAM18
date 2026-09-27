package com.klef.sdp.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.sdp.client.EventClient;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.entity.User;
import com.klef.sdp.service.UserService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(
            UserService userService,
            EventClient eventClient) {

        this.userService = userService;
    }

    // =========================================================
    // REGISTER
    // =========================================================

   
    @PostMapping("/register")
    public ResponseEntity<User> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(
                userService.register(request)
        );
    }

    // =========================================================
    // LOGIN
    // =========================================================

   
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                userService.login(request)
        );
    }

    // =========================================================
    // PROFILE
    // =========================================================

  
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @GetMapping("/profile")
    public ResponseEntity<User> profile(
            Authentication authentication) {

        String email =
                authentication.getName();

        return ResponseEntity.ok(
                userService.getUserByEmail(email)
        );
    }

    // =========================================================
    // DISPLAY ALL USERS
    // ADMIN ONLY
    // =========================================================


    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayAllUsers")
    public ResponseEntity<List<User>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers()
        );
    }

    // =========================================================
    // DISPLAY USER BY ID
    // ADMIN ONLY
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayUserById/{id}")
    public ResponseEntity<User> getUserById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                userService.getUserById(id)
        );
    }

    // =========================================================
    // UPDATE USER
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @PutMapping("/update/{id}")
    public ResponseEntity<User> updateUserById(
            @PathVariable Integer id,
            @Valid @RequestBody User user,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.updateUserById(
                        id,
                        user,
                        authentication
                )
        );
    }

    // =========================================================
    // DELETE USER
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteUserById(
            @PathVariable Integer id,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.deleteUserById(
                        id,
                        authentication
                )
        );
    }
   
}