package com.codepilot.user;

import com.codepilot.security.AuthCookieService;
import com.codepilot.security.CurrentUser;
import com.codepilot.user.dto.ChangePasswordRequest;
import com.codepilot.user.dto.DeleteAccountRequest;
import com.codepilot.user.dto.SettingsDto;
import com.codepilot.user.dto.UpdateProfileRequest;
import com.codepilot.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
@Tag(name = "Users")
public class UserController {

    private final UserService userService;
    private final AuthCookieService cookieService;

    public UserController(UserService userService, AuthCookieService cookieService) {
        this.userService = userService;
        this.cookieService = cookieService;
    }

    @GetMapping
    @Operation(summary = "Current user profile")
    public UserResponse me() {
        return UserResponse.from(userService.get(CurrentUser.id()));
    }

    @PutMapping
    @Operation(summary = "Update profile")
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        return UserResponse.from(userService.updateProfile(CurrentUser.id(), request));
    }

    @PutMapping("/password")
    @Operation(summary = "Change password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(CurrentUser.id(), request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @Operation(summary = "Permanently delete the account and all of its data")
    public ResponseEntity<Void> delete(@Valid @RequestBody DeleteAccountRequest request) {
        userService.deleteAccount(CurrentUser.id(), request.password());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookieService.clear().toString()).build();
    }

    @GetMapping("/settings")
    @Operation(summary = "Get user settings")
    public SettingsDto settings() {
        return SettingsDto.from(userService.getSettings(CurrentUser.id()));
    }

    @PutMapping("/settings")
    @Operation(summary = "Update user settings")
    public SettingsDto updateSettings(@Valid @RequestBody SettingsDto dto) {
        return SettingsDto.from(userService.updateSettings(CurrentUser.id(), dto));
    }
}
