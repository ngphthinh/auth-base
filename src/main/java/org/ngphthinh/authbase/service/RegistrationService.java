package org.ngphthinh.authbase.service;

import org.ngphthinh.authbase.dto.request.RegisterRequest;
import org.ngphthinh.authbase.dto.response.RegisterResponse;
import org.ngphthinh.authbase.enums.RoleName;
import org.ngphthinh.authbase.entity.User;
import org.ngphthinh.authbase.exception.EmailExistsException;
import org.ngphthinh.authbase.mapper.UserMapper;
import org.ngphthinh.authbase.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailExistsException();
        }

        User user = userMapper.toUser(request, email, request.getFullName().trim(),
                passwordEncoder.encode(request.getPassword()), UUID.randomUUID(), RoleName.CUSTOMER);
        try {
            User saved = userRepository.saveAndFlush(user);
            return userMapper.toRegisterResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new EmailExistsException();
        }
    }
}
