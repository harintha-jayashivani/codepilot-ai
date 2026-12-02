package com.codepilot.analysis.dto;

import com.codepilot.analysis.GeneratedTest;

public record GeneratedTestResponse(Long id, String framework, String name, String type, String description,
                                    String code, String explanation) {

    public static GeneratedTestResponse from(GeneratedTest t) {
        return new GeneratedTestResponse(t.getId(), t.getFramework(), t.getTestName(), t.getTestType(),
                t.getDescription(), t.getCode(), t.getExplanation());
    }
}
