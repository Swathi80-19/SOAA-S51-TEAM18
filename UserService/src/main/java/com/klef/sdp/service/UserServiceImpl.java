package com.klef.sdp.service;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.klef.sdp.client.BookingClient;
import com.klef.sdp.client.EventClient;
import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Event;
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
    private final EventClient eventClient;

    public UserServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            BookingClient bookingClient,
            EventClient eventClient) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.bookingClient = bookingClient;
        this.eventClient = eventClient;
    }

    // =====================================================
    // REGISTER
    // =====================================================

    @Override
    public User register(RegisterRequest request) {

        if (request.getEmail() == null ||
                request.getEmail().trim().isEmpty()) {

            throw new RuntimeException("Email is required");
        }

        if (request.getPassword() == null ||
                request.getPassword().trim().isEmpty()) {

            throw new RuntimeException("Password is required");
        }

        String email = request.getEmail().trim();

        if (userRepository.existsByEmail(email)) {

            throw new RuntimeException(
                    "Email already registered");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(email);

        user.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        user.setContact(request.getContact());

        
        if (request.getRole() == null) {

            user.setRole(Role.USER);

        } else if (request.getRole() == Role.ADMIN) {

            throw new RuntimeException(
                    "ADMIN registration is not allowed");

        } else {

            user.setRole(request.getRole());
        }

        return userRepository.save(user);
    }

    // =====================================================
    // LOGIN
    // =====================================================

    @Override
    public LoginResponse login(LoginRequest request) {

        User user = userRepository
                .findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "Invalid email or password");
        }

        
        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole());

        return new LoginResponse(
                token,
                "Login successful");
    }

    // =====================================================
    // GET USER BY EMAIL
    // =====================================================

    @Override
    public User getUserByEmail(String email) {

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"));
    }

    // =====================================================
    // GET USER BY ID
    // =====================================================

    @Override
    public User getUserById(Integer id) {

        return userRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found with ID: "
                                        + id));
    }

    // =====================================================
    // GET ALL USERS
    // =====================================================

    @Override
    public List<User> getAllUsers() {

        return userRepository.findAll();
    }

    // =====================================================
    // UPDATE USER
    // =====================================================

    @Override
    public User updateUserById(
            Integer id,
            User updatedUser,
            Authentication authentication) {

        User existingUser = userRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found with ID: "
                                        + id));

        String loggedInEmail =
                authentication.getName();

        boolean isAdmin =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN"));

       
        if (!isAdmin &&
                !existingUser.getEmail()
                        .equalsIgnoreCase(
                                loggedInEmail)) {

            throw new RuntimeException(
                    "You are not authorized to update this user");
        }

        // NAME
        if (updatedUser.getName() != null &&
                !updatedUser.getName()
                        .trim()
                        .isEmpty()) {

            existingUser.setName(
                    updatedUser.getName().trim());
        }

        // EMAIL
        if (updatedUser.getEmail() != null &&
                !updatedUser.getEmail()
                        .trim()
                        .isEmpty()) {

            String newEmail =
                    updatedUser.getEmail().trim();

            if (!existingUser.getEmail()
                    .equalsIgnoreCase(newEmail)) {

                if (userRepository
                        .existsByEmail(newEmail)) {

                    throw new RuntimeException(
                            "Email already registered");
                }

                existingUser.setEmail(newEmail);
            }
        }

        // CONTACT
        if (updatedUser.getContact() != null &&
                !updatedUser.getContact()
                        .trim()
                        .isEmpty()) {

            existingUser.setContact(
                    updatedUser.getContact().trim());
        }

        // PASSWORD
        if (updatedUser.getPassword() != null &&
                !updatedUser.getPassword()
                        .trim()
                        .isEmpty()) {

            existingUser.setPassword(
                    passwordEncoder.encode(
                            updatedUser.getPassword()));
        }

       
        if (isAdmin &&
                updatedUser.getRole() != null) {

            existingUser.setRole(
                    updatedUser.getRole());
        }

        return userRepository.save(existingUser);
    }

    // =====================================================
    // DELETE USER
    // =====================================================

    @Override
    public String deleteUserById(
            Integer id,
            Authentication authentication) {

        User user = userRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found with ID: "
                                        + id));

        String loggedInEmail =
                authentication.getName();

        boolean isAdmin =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN"));

       
        if (!isAdmin &&
                !user.getEmail()
                        .equalsIgnoreCase(
                                loggedInEmail)) {

            throw new RuntimeException(
                    "You are not authorized to delete this user");
        }

        userRepository.delete(user);

        return "User deleted successfully";
    }

    // =====================================================
    // BOOKING SERVICE
    // =====================================================

    // =========================
    // GET BOOKING
    // =========================

    @Override
    public BookingResponse getBookingById(
            int bookingId,
            String authorization) {

        return bookingClient.getBookingById(
                bookingId,
                authorization);
    }

    // =========================
    // CHECK AVAILABILITY
    // =========================

    @Override
    public AvailabilityResponse checkAvailability(
            int eventId,
            String authorization) {

        return bookingClient.checkAvailability(
                eventId,
                authorization);
    }

    // =========================
    // HOLD SEATS
    // =========================

    @Override
    public BookingResponse holdSeats(
            HoldRequest request,
            String authorization) {

        return bookingClient.holdSeats(
                request,
                authorization);
    }

    // =========================
    // CONFIRM BOOKING
    // =========================

    @Override
    public BookingResponse confirmBooking(
            int bookingId,
            String authorization) {

        return bookingClient.confirmBooking(
                bookingId,
                authorization);
    }

    // =========================
    // CANCEL BOOKING
    // =========================

    @Override
    public BookingResponse cancelBooking(
            int bookingId,
            String authorization) {

        return bookingClient.cancelBooking(
                bookingId,
                authorization);
    }

    // =========================
    // USERS BY EVENT
    // =========================

    @Override
    public List<UserResponse> displayUsersByEventId(
            Integer eventId) {

        return bookingClient.displayUsersByEventId(
                eventId);
    }

    // =====================================================
    // EVENT SERVICE
    // =====================================================

    // =========================
    // DISPLAY ALL EVENTS
    // =========================

    @Override
    public List<Event> displayEvents(
            String authorization) {

        return eventClient.displayEvents(
                authorization);
    }

    // =========================
    // DISPLAY EVENT BY ID
    // =========================

    @Override
    public Event displayEventById(
            Integer id,
            String authorization) {

        return eventClient.displayEventById(
                id,
                authorization);
    }

    // =========================
    // EVENTS BY PRICE
    // =========================

    @Override
    public List<Event> getEventsByPrice(
            double price,
            String authorization) {

        return eventClient.getEventsByPrice(
                price,
                authorization);
    }

    // =========================
    // USERS BY EVENT
    // =========================

    @Override
    public List<UserResponse> getUsersByEventId(
            Integer eventId,
            String authorization) {

        return eventClient.getUsersByEventId(
                eventId,
                authorization);
    }
}