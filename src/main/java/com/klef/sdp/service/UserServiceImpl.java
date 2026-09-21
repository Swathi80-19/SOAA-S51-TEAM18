package com.klef.sdp.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.klef.sdp.client.BookingClient;
import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.entity.Role;
import com.klef.sdp.entity.User;
import com.klef.sdp.repository.UserRepository;
import com.klef.sdp.security.JwtUtil;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final BookingClient bookingClient;

    public UserServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            BookingClient bookingClient) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.bookingClient = bookingClient;
    }

        // REGISTER
    
    @Override
    public User register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());

        user.setPassword(
            passwordEncoder.encode(request.getPassword())
        );

        user.setContact(request.getContact());

        // Role comes from registration request
        user.setRole(request.getRole());

        return userRepository.save(user);
    }

        // LOGIN
    
    @Override
    public LoginResponse login(LoginRequest request) {

        User user = userRepository
                .findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "Invalid email or password"
            );
        }

        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );

        return new LoginResponse(
                token,
                "Login successful"
        );
    }

        // GET USER BY EMAIL
    
    @Override
    public User getUserByEmail(String email) {

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );
    }

        // GET USER BY ID
    
    @Override
    public User getUserById(Integer id) {

        return userRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found with ID: " + id
                        )
                );
    }

        // GET ALL USERS
    
    @Override
    public List<User> getAllUsers() {

        return userRepository.findAll();
    }

        // UPDATE USER

    @Override
    public User updateUserById(
            Integer id,
            User updatedUser) {

        User existingUser =
                userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found with ID: " + id
                        )
                );

        existingUser.setName(
                updatedUser.getName()
        );

        existingUser.setEmail(
                updatedUser.getEmail()
        );

        existingUser.setContact(
                updatedUser.getContact()
        );

        if (updatedUser.getPassword() != null &&
                !updatedUser.getPassword().isEmpty()) {

            existingUser.setPassword(
                    passwordEncoder.encode(
                            updatedUser.getPassword()
                    )
            );
        }

        return userRepository.save(existingUser);
    }

        // DELETE USER
    
    @Override
    public String deleteUserById(Integer id) {

        User user =
                userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found with ID: " + id
                        )
                );

        userRepository.delete(user);

        return "User deleted successfully";
    }

        // BOOKING SERVICE
    
    @Override
    public BookingResponse getBookingById(int bookingId) {

        return bookingClient.getBookingById(bookingId);
    }

    @Override
    public AvailabilityResponse checkAvailability(int eventId) {

        return bookingClient.checkAvailability(eventId);
    }

    @Override
    public BookingResponse holdSeats(HoldRequest request) {

        return bookingClient.holdSeats(request);
    }

    @Override
    public BookingResponse confirmBooking(int bookingId) {

        return bookingClient.confirmBooking(bookingId);
    }

    @Override
    public BookingResponse cancelBooking(int bookingId) {

        return bookingClient.cancelBooking(bookingId);
    }
}