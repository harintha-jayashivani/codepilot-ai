package com.codepilot.user;

import com.codepilot.exception.ApiException;
import com.codepilot.security.AuthenticatedUser;
import com.codepilot.security.JwtService;
import com.codepilot.user.dto.LoginRequest;
import com.codepilot.user.dto.RegisterRequest;
import java.util.Locale;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** Used to keep login timing constant when the email does not exist (prevents user enumeration). */
    private final String dummyHash;

    private final UserRepository users;
    private final UserSettingsRepository settings;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, UserSettingsRepository settings, PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.users = users;
        this.settings = settings;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode("timing-equalisation-placeholder");
    }

    public record AuthResult(User user, String token) { }

    @Transactional
    public AuthResult register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user = users.save(new User(email, passwordEncoder.encode(request.password()),
                request.displayName().trim()));
        settings.save(new UserSettings(user.getId()));
        return new AuthResult(user, issueToken(user));
    }

    @Transactional(readOnly = true)
    public AuthResult login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(normalizeEmail(request.email())).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return new AuthResult(user, issueToken(user));
    }

    private String issueToken(User user) {
        return jwtService.issueAccessToken(new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole().name()));
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
