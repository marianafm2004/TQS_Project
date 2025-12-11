//A simplified version for this first iteration

package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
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
    private final PasswordEncoder passwordEncoder;

    // CONSTRUTOR ATUALIZADO: AdminCodeRepository removido
    public AuthService(AppUserRepository userRepo,
                       PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already in use");
        }

        UserRole role = parseRole(req.role());

        // LÓGICA DE ADMIN CODE REMOVIDA:
        if (role == UserRole.ADMIN) {
            System.out.println("ADMIN user registration accepted without code check.");
        }
        // FIM DA LÓGICA REMOVIDA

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
    
    public void verifyAdmin(Long userId) {
        AppUser user = getUserOrThrow(userId);
        if (user.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Access denied: only ADMIN role is permitted for this action.");
        }
    }

    private AuthUser toAuthUser(AppUser user) {
        return new AuthUser(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.isVerifiedOwner(),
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