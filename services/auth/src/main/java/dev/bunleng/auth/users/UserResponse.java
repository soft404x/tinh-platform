package dev.bunleng.auth.users;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String phone,
        String email,
        Role role
) { }
