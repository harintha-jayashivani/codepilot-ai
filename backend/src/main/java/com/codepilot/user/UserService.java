package com.codepilot.user;

import com.codepilot.exception.ApiException;
import com.codepilot.user.dto.ChangePasswordRequest;
import com.codepilot.user.dto.SettingsDto;
import com.codepilot.user.dto.UpdateProfileRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final UserSettingsRepository settingsRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, UserSettingsRepository settingsRepository, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.settingsRepository = settingsRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public User get(Long userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
    }

    @Transactional
    public User updateProfile(Long userId, UpdateProfileRequest request) {
        User user = get(userId);
        user.setDisplayName(request.displayName().trim());
        return user;
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = get(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public void deleteAccount(Long userId, String password) {
        User user = get(userId);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadCredentialsException("Password is incorrect");
        }
        users.delete(user);
    }

    @Transactional
    public UserSettings getSettings(Long userId) {
        return settingsRepository.findById(userId)
                .orElseGet(() -> settingsRepository.save(new UserSettings(userId)));
    }

    @Transactional
    public UserSettings updateSettings(Long userId, SettingsDto dto) {
        UserSettings settings = getSettings(userId);
        settings.setTheme(dto.theme());
        settings.setDefaultLanguage(dto.defaultLanguage());
        settings.setStoreSourceCode(dto.storeSourceCode());
        settings.setTestFrameworkJs(dto.testFrameworkJs());
        return settings;
    }
}
