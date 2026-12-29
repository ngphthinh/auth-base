package org.ngphthinh.authbase.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.ngphthinh.authbase.dto.request.RegisterRequest;
import org.ngphthinh.authbase.dto.response.RegisterResponse;
import org.ngphthinh.authbase.enums.RoleName;
import org.ngphthinh.authbase.entity.User;
import org.ngphthinh.authbase.exception.EmailExistsException;
import org.ngphthinh.authbase.mapper.UserMapper;
import org.ngphthinh.authbase.repository.UserRepository;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        registrationService = new RegistrationService(userRepository, passwordEncoder, userMapper);
    }

    @Test
    void registerNormalizesInputEncodesPasswordAndReturnsMappedResponse() {
        RegisterRequest request = RegisterRequest.builder()
                .email("  USER@Example.com ")
                .password("PlainPassword1!")
                .fullName("  Example User  ")
                .build();
        UUID id = UUID.randomUUID();
        User user = User.builder()
                .id(id)
                .email("user@example.com")
                .password("encoded-password")
                .fullName("Example User")
                .role(RoleName.CUSTOMER)
                .build();
        RegisterResponse expected = RegisterResponse.builder()
                .id(id)
                .email("user@example.com")
                .role(RoleName.CUSTOMER)
                .build();

        when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("PlainPassword1!")).thenReturn("encoded-password");
        when(userMapper.toUser(eq(request), eq("user@example.com"), eq("Example User"),
                eq("encoded-password"), any(UUID.class), eq(RoleName.CUSTOMER))).thenReturn(user);
        when(userRepository.saveAndFlush(user)).thenReturn(user);
        when(userMapper.toRegisterResponse(user)).thenReturn(expected);

        RegisterResponse actual = registrationService.register(request);

        assertEquals(expected.getId(), actual.getId());
        assertEquals(expected.getEmail(), actual.getEmail());
        assertEquals(expected.getRole(), actual.getRole());
        verify(userRepository).saveAndFlush(user);
    }

    @Test
    void registerRejectsEmailThatAlreadyExists() {
        RegisterRequest request = RegisterRequest.builder()
                .email("taken@example.com")
                .password("PlainPassword1!")
                .fullName("Example User")
                .build();
        when(userRepository.existsByEmailIgnoreCase("taken@example.com")).thenReturn(true);

        EmailExistsException exception = assertThrows(EmailExistsException.class,
                () -> registrationService.register(request));

        assertEquals("EMAIL_EXISTS", exception.getErrorCode());
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerConvertsConcurrentUniqueConstraintViolationToEmailExists() {
        RegisterRequest request = RegisterRequest.builder()
                .email("race@example.com")
                .password("PlainPassword1!")
                .fullName("Example User")
                .build();
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("race@example.com")
                .password("encoded-password")
                .fullName("Example User")
                .role(RoleName.CUSTOMER)
                .build();
        when(userRepository.existsByEmailIgnoreCase("race@example.com")).thenReturn(false);
        when(passwordEncoder.encode("PlainPassword1!")).thenReturn("encoded-password");
        when(userMapper.toUser(eq(request), eq("race@example.com"), eq("Example User"),
                eq("encoded-password"), any(UUID.class), eq(RoleName.CUSTOMER))).thenReturn(user);
        when(userRepository.saveAndFlush(user)).thenThrow(new DataIntegrityViolationException("unique email"));

        EmailExistsException exception = assertThrows(EmailExistsException.class,
                () -> registrationService.register(request));

        assertEquals("EMAIL_EXISTS", exception.getErrorCode());
        verify(userMapper, never()).toRegisterResponse(any(User.class));
    }
}
