package com.codepilot.security;

/**
 * Principal stored in the security context. Holds only non-sensitive identity data.
 */
public record AuthenticatedUser(Long id, String email, String role) {
}
