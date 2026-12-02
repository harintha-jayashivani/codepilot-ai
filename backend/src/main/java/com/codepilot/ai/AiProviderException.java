package com.codepilot.ai;

public class AiProviderException extends RuntimeException {

    public enum Kind {
        NOT_CONFIGURED,
        UNAVAILABLE,
        RATE_LIMITED,
        TIMEOUT,
        INVALID_RESPONSE,
        REFUSED,
        INPUT_TOO_LARGE
    }

    private final Kind kind;

    public AiProviderException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public AiProviderException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }
}
