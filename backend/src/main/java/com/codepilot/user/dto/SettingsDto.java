package com.codepilot.user.dto;

import com.codepilot.common.Language;
import com.codepilot.user.UserSettings;
import jakarta.validation.constraints.NotNull;

public record SettingsDto(
        @NotNull UserSettings.Theme theme,
        @NotNull Language defaultLanguage,
        @NotNull Boolean storeSourceCode,
        @NotNull UserSettings.JsTestFramework testFrameworkJs) {

    public static SettingsDto from(UserSettings s) {
        return new SettingsDto(s.getTheme(), s.getDefaultLanguage(), s.isStoreSourceCode(), s.getTestFrameworkJs());
    }
}
