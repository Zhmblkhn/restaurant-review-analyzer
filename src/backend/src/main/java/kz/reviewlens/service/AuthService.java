package kz.reviewlens.service;

import java.util.Locale;
import kz.reviewlens.dto.LoginRequest;
import kz.reviewlens.dto.LoginResponse;
import kz.reviewlens.dto.UserResponse;
import kz.reviewlens.exception.NotFoundException;
import kz.reviewlens.model.User;
import kz.reviewlens.repository.UserRepository;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.security.TokenService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.dummyHash = passwordEncoder.encode("dummy");
    }

    public LoginResponse login(LoginRequest request) {
        User user = users.findByEmail(request.email().strip().toLowerCase(Locale.ROOT)).orElse(null);
        // the hash is checked even for an unknown email, otherwise response time shows which emails exist
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !matches || !user.isEnabled()) {
            throw new BadCredentialsException("Wrong email or password");
        }
        String token = tokens.createToken(user.getId());
        return new LoginResponse(token, "Bearer", tokens.getTtlSeconds(), UserResponse.from(user));
    }

    public UserResponse getProfile(CurrentUser currentUser) {
        return users.findById(currentUser.id())
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
