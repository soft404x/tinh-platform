package dev.bunleng.auth.users;

import dev.bunleng.auth.authentication.RegisterRequest;
import dev.bunleng.auth.common.ApiException;
import dev.bunleng.auth.common.DuplicateUserException;
import dev.bunleng.auth.common.InvalidPasswordException;
import dev.bunleng.auth.common.PhoneNumberNormalizer;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class AuthService {
    AuthService(
            UserRepository userRepository,
            PhoneNumberNormalizer phoneNumberNormalizer,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.phoneNormalizer = phoneNumberNormalizer;
        this.passwordEncoder = passwordEncoder;
    }

    private final UserRepository userRepository;
    private final PhoneNumberNormalizer phoneNormalizer;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void register(RegisterRequest request) {
        String phone = phoneNormalizer.normalize(request.phone());

        boolean phoneTaken = userRepository.existsByPhone(phone);
        boolean emailTaken = request.email() != null
                && userRepository.existsByEmail(request.email());

        if (phoneTaken || emailTaken) {
            throw new ApiException(HttpStatus.CONFLICT, "Unable to register with these details");
        }

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long");
        }

        User user = new User();
        user.setFullName(request.fullName());
        user.changePhone(request.phone());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));

        userRepository.save(user);
    }
}
