package com.codepilot.user;

import com.codepilot.security.AuthCookieService;
import com.codepilot.security.JwtService;
import com.codepilot.user.dto.LoginRequest;
import com.codepilot.user.dto.RegisterRequest;
import com.codepilot.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService cookieService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, AuthCookieService cookieService, JwtService jwtService) {
        this.authService = authService;
        this.cookieService = cookieService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @Operation(summary = "Create an account and start a session (sets an HttpOnly cookie)")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthService.AuthResult result = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, cookieService.create(result.token(), jwtService.ttl()).toString())
                .body(UserResponse.from(result.user()));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in (sets an HttpOnly cookie)")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.AuthResult result = authService.login(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieService.create(result.token(), jwtService.ttl()).toString())
                .body(UserResponse.from(result.user()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out (clears the session cookie)")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieService.clear().toString())
                .build();
    }
}
