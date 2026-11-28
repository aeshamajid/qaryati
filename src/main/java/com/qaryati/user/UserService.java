
package com.qaryati.user;

import com.qaryati.audit.AuditLogService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered");
        }

        String role = request.getRole().toUpperCase();

        if (!role.equals("ADMIN")
                && !role.equals("EDITOR")
                && !role.equals("REVIEWER")) {
            throw new IllegalArgumentException("Invalid user role");
        }

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setActive(true);

        User savedUser = userRepository.save(user);

        auditLogService.logAction(
                "USER",
                savedUser.getId(),
                "CREATE",
                null,
                "{\"fullName\":\"" + escape(savedUser.getFullName())
                        + "\",\"email\":\"" + escape(savedUser.getEmail())
                        + "\",\"role\":\"" + savedUser.getRole()
                        + "\",\"active\":true}",
                null
        );

        return toResponse(savedUser);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public UserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        return toResponse(user);
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        if (!user.getEmail().equalsIgnoreCase(request.getEmail())
                && userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered");
        }

        String oldValues = "{\"fullName\":\"" + escape(user.getFullName())
                + "\",\"email\":\"" + escape(user.getEmail()) + "\"}";

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());

        User updatedUser = userRepository.save(user);

        String newValues = "{\"fullName\":\"" + escape(updatedUser.getFullName())
                + "\",\"email\":\"" + escape(updatedUser.getEmail()) + "\"}";

        auditLogService.logAction(
                "USER", updatedUser.getId(), "UPDATE",
                oldValues, newValues, null
        );

        return toResponse(updatedUser);
    }

    @Transactional
    public UserResponse updateUserStatus(
            Long id,
            UpdateUserStatusRequest request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        String oldValues = "{\"active\":" + user.isActive() + "}";

        user.setActive(request.getActive());

        User updatedUser = userRepository.save(user);

        String newValues = "{\"active\":" + updatedUser.isActive() + "}";

        auditLogService.logAction(
                "USER", updatedUser.getId(), "STATUS_UPDATE",
                oldValues, newValues, null
        );

        return toResponse(updatedUser);
    }

    @Transactional
    public UserResponse updateUserRole(
            Long id,
            UpdateUserRoleRequest request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        String role = request.getRole().toUpperCase();

        if (!role.equals("ADMIN")
                && !role.equals("EDITOR")
                && !role.equals("REVIEWER")) {
            throw new IllegalArgumentException("Invalid user role");
        }

        String oldValues = "{\"role\":\"" + user.getRole() + "\"}";

        user.setRole(role);

        User updatedUser = userRepository.save(user);

        String newValues = "{\"role\":\"" + updatedUser.getRole() + "\"}";

        auditLogService.logAction(
                "USER", updatedUser.getId(), "ROLE_UPDATE",
                oldValues, newValues, null
        );

        return toResponse(updatedUser);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
