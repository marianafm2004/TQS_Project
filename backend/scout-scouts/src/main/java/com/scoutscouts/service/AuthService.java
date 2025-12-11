//A simplified version for this first iteration

package com.scoutscouts.service;

import com.scoutscouts.model.AdminCode;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AdminCodeRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.AuthDtos.AuthResponse;
import com.scoutscouts.web.dto.AuthDtos.AuthUser;
import com.scoutscouts.web.dto.AuthDtos.LoginRequest;
import com.scoutscouts.web.dto.AuthDtos.RegisterRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final AppUserRepository userRepo;
    private final AdminCodeRepository adminCodeRepo;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository userRepo,
                       AdminCodeRepository adminCodeRepo,
                       PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.adminCodeRepo = adminCodeRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already in use");
        }

        UserRole role = parseRole(req.role());

        // If registering as ADMIN, validate admin code (very simple example)
        if (role == UserRole.ADMIN) {
            AdminCode code = adminCodeRepo.findFirstByActiveTrue()
                    .orElseThrow(() -> new IllegalStateException("No active admin code configured"));
            if (req.adminCode() == null || req.adminCode().isBlank()) {
                throw new IllegalArgumentException("Admin code required for admin registration");
            }
            // In real life, adminCode would also be hashed; for now assume plain text
            if (!passwordEncoder.matches(req.adminCode(), code.getCodeHash())) {
                throw new IllegalArgumentException("Invalid admin code");
            }
        }

        AppUser user = new AppUser();
        user.setFullName(req.fullName());
        user.setEmail(req.email());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(role);
        user.setVerifiedOwner(role == UserRole.OWNER); // simple assumption

        userRepo.save(user);

        return new AuthResponse(toAuthUser(user));
    }

    public AuthResponse login(LoginRequest req) {
        AppUser user = userRepo.findByEmail(req.email())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
    
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
    
        // Verificar se usuário está ativo
        if (!user.isActive()) {
            throw new IllegalArgumentException("Account is deactivated");
        }
    
        return new AuthResponse(toAuthUser(user));
    }

    public AppUser getUserOrThrow(Long id) {
        return userRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private AuthUser toAuthUser(AppUser user) {
        return new AuthUser(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.isVerifiedOwner(),
                // NOVOS CAMPOS DO RATING
                user.getAvgRating(),
                user.getRatingCount()
        );
    }

    private UserRole parseRole(String roleString) {
        if (roleString == null || roleString.isBlank()) {
            return UserRole.RENTER;
        }
        try {
            return UserRole.valueOf(roleString.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid role: " + roleString);
        }
    }
}
