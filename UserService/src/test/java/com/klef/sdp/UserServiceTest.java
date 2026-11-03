
package com.klef.sdp;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klef.sdp.client.BookingClient;
import com.klef.sdp.dto.*;
import com.klef.sdp.entity.*;
import com.klef.sdp.repository.UserRepository;
import com.klef.sdp.security.JwtUtil;
import com.klef.sdp.service.UserServiceImpl;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private BookingClient bookingClient;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private Authentication adminAuth;
    private Authentication userAuth;

    @BeforeEach
    void setUp() {

        user = new User(
                1,
                "Test User",
                "test@gmail.com",
                "encodedPassword",
                "9876543210",
                Role.USER
        );

        adminAuth = new UsernamePasswordAuthenticationToken(
                "admin@gmail.com",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );

        userAuth = new UsernamePasswordAuthenticationToken(
                "test@gmail.com",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    // =====================================================
    // REGISTER TEST CASES
    // =====================================================

    @Test
    void testRegisterSuccess() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                "password123",
                "9876543210"
        );

        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        User result = userService.register(request);

        assertNotNull(result);
        assertEquals("test@gmail.com", result.getEmail());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void testRegisterDefaultRole() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                "password123",
                "9876543210"
        );

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.register(request);

        assertEquals(Role.USER, result.getRole());
    }

    @Test
    void testRegisterWithUserRole() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                "password123",
                "9876543210"
        );

        request.setRole(Role.USER);

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.register(request);

        assertEquals(Role.USER, result.getRole());
    }

    @Test
    void testRegisterWithOrganizerRole() {

        RegisterRequest request = new RegisterRequest(
                "Organizer",
                "organizer@gmail.com",
                "password123",
                "9876543210"
        );

        request.setRole(Role.ORGANIZER);

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.register(request);

        assertEquals(Role.ORGANIZER, result.getRole());
    }

    @Test
    void testRegisterWithNullEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                null,
                "password123",
                "9876543210"
        );

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.register(request)
        );

        assertEquals("Email is required", exception.getMessage());

        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterWithBlankEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "   ",
                "password123",
                "9876543210"
        );

        assertThrows(
                RuntimeException.class,
                () -> userService.register(request)
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterWithNullPassword() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                null,
                "9876543210"
        );

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.register(request)
        );

        assertEquals("Password is required", exception.getMessage());
    }

    @Test
    void testRegisterWithBlankPassword() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                "   ",
                "9876543210"
        );

        assertThrows(
                RuntimeException.class,
                () -> userService.register(request)
        );
    }

    @Test
    void testRegisterWithExistingEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                "password123",
                "9876543210"
        );

        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(true);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.register(request)
        );

        assertEquals(
                "Email already registered",
                exception.getMessage()
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterWithAdminRole() {

        RegisterRequest request = new RegisterRequest(
                "Admin",
                "admin@gmail.com",
                "password123",
                "9876543210"
        );

        request.setRole(Role.ADMIN);

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.register(request)
        );

        assertEquals(
                "ADMIN registration is not allowed",
                exception.getMessage()
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterTrimsEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "  test@gmail.com  ",
                "password123",
                "9876543210"
        );

        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.register(request);

        assertEquals("test@gmail.com", result.getEmail());
    }

    @Test
    void testRegisterEncodesPassword() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@gmail.com",
                "password123",
                "9876543210"
        );

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.register(request);

        assertEquals("hashedPassword", result.getPassword());

        verify(passwordEncoder).encode("password123");
    }

    // =====================================================
    // LOGIN TEST CASES
    // =====================================================

    @Test
    void testLoginSuccess() {

        LoginRequest request = new LoginRequest(
                "test@gmail.com",
                "password123"
        );

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "password123",
                "encodedPassword"
        )).thenReturn(true);

        when(jwtUtil.generateToken("test@gmail.com", Role.USER))
                .thenReturn("mock-jwt-token");

        LoginResponse response = userService.login(request);

        assertNotNull(response);
        assertEquals("mock-jwt-token", response.getToken());
        assertEquals("Login successful", response.getMessage());

        verify(jwtUtil).generateToken("test@gmail.com", Role.USER);
    }

    @Test
    void testLoginWithInvalidEmail() {

        LoginRequest request = new LoginRequest(
                "wrong@gmail.com",
                "password123"
        );

        when(userRepository.findByEmail("wrong@gmail.com"))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.login(request)
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(jwtUtil, never()).generateToken(anyString(), any());
    }

    @Test
    void testLoginWithWrongPassword() {

        LoginRequest request = new LoginRequest(
                "test@gmail.com",
                "wrongPassword"
        );

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "wrongPassword",
                "encodedPassword"
        )).thenReturn(false);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.login(request)
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(jwtUtil, never()).generateToken(anyString(), any());
    }

    @Test
    void testLoginDoesNotGenerateTokenForInvalidPassword() {

        LoginRequest request = new LoginRequest(
                "test@gmail.com",
                "wrong"
        );

        when(userRepository.findByEmail(anyString()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(false);

        assertThrows(
                RuntimeException.class,
                () -> userService.login(request)
        );

        verify(jwtUtil, never()).generateToken(anyString(), any());
    }

    // =====================================================
    // GET USER BY EMAIL
    // =====================================================

    @Test
    void testGetUserByEmailSuccess() {

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        User result = userService.getUserByEmail("test@gmail.com");

        assertNotNull(result);
        assertEquals("test@gmail.com", result.getEmail());
    }

    @Test
    void testGetUserByEmailNotFound() {

        when(userRepository.findByEmail("wrong@gmail.com"))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.getUserByEmail("wrong@gmail.com")
        );

        assertEquals("User not found", exception.getMessage());
    }

    // =====================================================
    // GET USER BY ID
    // =====================================================

    @Test
    void testGetUserByIdSuccess() {

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        User result = userService.getUserById(1);

        assertNotNull(result);
        assertEquals(1, result.getId());
    }

    @Test
    void testGetUserByIdNotFound() {

        when(userRepository.findById(99))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.getUserById(99)
        );

        assertEquals(
                "User not found with ID: 99",
                exception.getMessage()
        );
    }

    // =====================================================
    // GET ALL USERS
    // =====================================================

    @Test
    void testGetAllUsersSuccess() {

        User secondUser = new User(
                2,
                "Second User",
                "second@gmail.com",
                "encodedPassword",
                "9876543211",
                Role.USER
        );

        when(userRepository.findAll())
                .thenReturn(Arrays.asList(user, secondUser));

        List<User> result = userService.getAllUsers();

        assertEquals(2, result.size());
    }

    @Test
    void testGetAllUsersEmpty() {

        when(userRepository.findAll())
                .thenReturn(Collections.emptyList());

        List<User> result = userService.getAllUsers();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // =====================================================
    // UPDATE USER
    // =====================================================

    @Test
    void testUpdateUserAsAdmin() {

        User updated = new User(
                null,
                "Updated Name",
                "updated@gmail.com",
                null,
                "9999999999",
                Role.ORGANIZER
        );

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail("updated@gmail.com"))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, adminAuth);

        assertEquals("Updated Name", result.getName());
        assertEquals("updated@gmail.com", result.getEmail());
        assertEquals("9999999999", result.getContact());
        assertEquals(Role.ORGANIZER, result.getRole());
    }

    @Test
    void testUpdateOwnProfileAsUser() {

        User updated = new User();
        updated.setName("New Name");

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, userAuth);

        assertEquals("New Name", result.getName());
    }

    @Test
    void testUpdateAnotherUserForbidden() {

        Authentication otherUserAuth =
                new UsernamePasswordAuthenticationToken(
                        "other@gmail.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.updateUserById(
                        1,
                        new User(),
                        otherUserAuth
                )
        );

        assertEquals(
                "You are not authorized to update this user",
                exception.getMessage()
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void testUpdateEmailSuccess() {

        User updated = new User();
        updated.setEmail("new@gmail.com");

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail("new@gmail.com"))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, userAuth);

        assertEquals("new@gmail.com", result.getEmail());
    }

    @Test
    void testUpdateWithExistingEmail() {

        User updated = new User();
        updated.setEmail("existing@gmail.com");

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail("existing@gmail.com"))
                .thenReturn(true);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.updateUserById(1, updated, userAuth)
        );

        assertEquals(
                "Email already registered",
                exception.getMessage()
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void testUpdateSameEmail() {

        User updated = new User();
        updated.setEmail("TEST@gmail.com");

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, userAuth);

        assertEquals("test@gmail.com", result.getEmail());

        verify(userRepository, never()).existsByEmail(anyString());
    }

    @Test
    void testUpdatePasswordSuccess() {

        User updated = new User();
        updated.setPassword("newPassword");

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.encode("newPassword"))
                .thenReturn("newEncodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, userAuth);

        assertEquals("newEncodedPassword", result.getPassword());

        verify(passwordEncoder).encode("newPassword");
    }

    @Test
    void testNonAdminCannotChangeRole() {

        User updated = new User();
        updated.setRole(Role.ADMIN);

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, userAuth);

        assertEquals(Role.USER, result.getRole());
    }

    @Test
    void testUpdateIgnoresNullAndBlankFields() {

        User updated = new User();
        updated.setName(" ");
        updated.setEmail("");
        updated.setContact(" ");
        updated.setPassword(null);

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.updateUserById(1, updated, userAuth);

        assertEquals("Test User", result.getName());
        assertEquals("test@gmail.com", result.getEmail());
        assertEquals("9876543210", result.getContact());
        assertEquals("encodedPassword", result.getPassword());

        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void testUpdateUserNotFound() {

        when(userRepository.findById(99))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.updateUserById(
                        99,
                        new User(),
                        adminAuth
                )
        );

        assertEquals(
                "User not found with ID: 99",
                exception.getMessage()
        );
    }

    // =====================================================
    // DELETE USER
    // =====================================================

    @Test
    void testDeleteUserAsAdmin() {

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        String result = userService.deleteUserById(1, adminAuth);

        assertEquals("User deleted successfully", result);

        verify(userRepository).delete(user);
    }

    @Test
    void testDeleteOwnAccount() {

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        String result = userService.deleteUserById(1, userAuth);

        assertEquals("User deleted successfully", result);

        verify(userRepository).delete(user);
    }

    @Test
    void testDeleteAnotherUserForbidden() {

        Authentication otherUserAuth =
                new UsernamePasswordAuthenticationToken(
                        "other@gmail.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.deleteUserById(1, otherUserAuth)
        );

        assertEquals(
                "You are not authorized to delete this user",
                exception.getMessage()
        );

        verify(userRepository, never()).delete(any());
    }

    @Test
    void testDeleteUserNotFound() {

        when(userRepository.findById(99))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.deleteUserById(99, adminAuth)
        );

        assertEquals(
                "User not found with ID: 99",
                exception.getMessage()
        );

        verify(userRepository, never()).delete(any());
    }

    // =====================================================
    // BOOKING OPERATIONS
    // =====================================================

    @Test
    void testGetBookingByIdSuccess() {

        BookingResponse response = BookingResponse.builder()
                .bookingId(10)
                .eventId(5)
                .userId(1)
                .seatsBooked(2)
                .build();

        when(bookingClient.getBookingById(10, "Bearer token"))
                .thenReturn(response);

        BookingResponse result =
                userService.getBookingById(10, "Bearer token");

        assertNotNull(result);
        assertEquals(10, result.getBookingId());

        verify(bookingClient).getBookingById(10, "Bearer token");
    }

    @Test
    void testGetBookingByIdException() {

        when(bookingClient.getBookingById(anyInt(), anyString()))
                .thenThrow(new RuntimeException("Booking service error"));

        assertThrows(
                RuntimeException.class,
                () -> userService.getBookingById(10, "Bearer token")
        );
    }

    @Test
    void testCheckAvailabilitySuccess() {

        AvailabilityResponse response = AvailabilityResponse.builder()
                .eventId(5)
                .eventName("Music Concert")
                .totalSeats(100)
                .availableSeats(80)
                .build();

        when(bookingClient.checkAvailability(5, "Bearer token"))
                .thenReturn(response);

        AvailabilityResponse result =
                userService.checkAvailability(5, "Bearer token");

        assertNotNull(result);
        assertEquals(5, result.getEventId());
        assertEquals(80, result.getAvailableSeats());

        verify(bookingClient).checkAvailability(5, "Bearer token");
    }

    @Test
    void testCheckAvailabilityException() {

        when(bookingClient.checkAvailability(anyInt(), anyString()))
                .thenThrow(new RuntimeException("Availability error"));

        assertThrows(
                RuntimeException.class,
                () -> userService.checkAvailability(5, "Bearer token")
        );
    }

    @Test
    void testHoldSeatsSuccess() {

        HoldRequest request = new HoldRequest(5, 1, 2);

        BookingResponse response = BookingResponse.builder()
                .bookingId(20)
                .eventId(5)
                .userId(1)
                .seatsBooked(2)
                .build();

        when(bookingClient.holdSeats(request, "Bearer token"))
                .thenReturn(response);

        BookingResponse result =
                userService.holdSeats(request, "Bearer token");

        assertNotNull(result);
        assertEquals(20, result.getBookingId());

        verify(bookingClient).holdSeats(request, "Bearer token");
    }

    @Test
    void testHoldSeatsException() {

        HoldRequest request = new HoldRequest(5, 1, 2);

        when(bookingClient.holdSeats(any(), anyString()))
                .thenThrow(new RuntimeException("Hold seats error"));

        assertThrows(
                RuntimeException.class,
                () -> userService.holdSeats(request, "Bearer token")
        );
    }

    @Test
    void testConfirmBookingSuccess() {

        BookingResponse response = BookingResponse.builder()
                .bookingId(10)
                .bookingStatus(BookingStatus.CONFIRMED)
                .build();

        when(bookingClient.confirmBooking(10, "Bearer token"))
                .thenReturn(response);

        BookingResponse result =
                userService.confirmBooking(10, "Bearer token");

        assertNotNull(result);
        assertEquals(BookingStatus.CONFIRMED, result.getBookingStatus());

        verify(bookingClient).confirmBooking(10, "Bearer token");
    }

    @Test
    void testConfirmBookingException() {

        when(bookingClient.confirmBooking(anyInt(), anyString()))
                .thenThrow(new RuntimeException("Confirm booking error"));

        assertThrows(
                RuntimeException.class,
                () -> userService.confirmBooking(10, "Bearer token")
        );
    }

    @Test
    void testCancelBookingSuccess() {

        BookingResponse response = BookingResponse.builder()
                .bookingId(10)
                .bookingStatus(BookingStatus.CANCELLED)
                .build();

        when(bookingClient.cancelBooking(10, "Bearer token"))
                .thenReturn(response);

        BookingResponse result =
                userService.cancelBooking(10, "Bearer token");

        assertNotNull(result);
        assertEquals(BookingStatus.CANCELLED, result.getBookingStatus());

        verify(bookingClient).cancelBooking(10, "Bearer token");
    }

    @Test
    void testCancelBookingException() {

        when(bookingClient.cancelBooking(anyInt(), anyString()))
                .thenThrow(new RuntimeException("Cancel booking error"));

        assertThrows(
                RuntimeException.class,
                () -> userService.cancelBooking(10, "Bearer token")
        );
    }
}
