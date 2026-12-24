package dev.bunleng.auth.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 255) String fullName,
        @NotBlank @Size(max = 30) String phone,
        @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) @Pattern(regexp = ".*\\d.*", message = "must contain a number") String password
) {
    public RegisterRequest {
        fullName = fullName == null ? null : fullName.strip().replaceAll("\\s+", " ");
        email = email == null || email.isBlank()
                ? null
                : email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "RegisterRequest[REDACTED]";
    }
}
