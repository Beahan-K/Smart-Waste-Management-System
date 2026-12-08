package com.smartwaste.service;

import com.smartwaste.dto.ForgotPasswordRequest;
import com.smartwaste.dto.RegisterRequest;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.exception.ApiException;
import com.smartwaste.model.Admin;
import com.smartwaste.model.User;
import com.smartwaste.repository.AdminRepository;
import com.smartwaste.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Registration, login for citizens and staff, and password reset. Passwords are only ever stored as BCrypt hashes. */
@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final AdminRepository admins;
    private final PasswordEncoder encoder;
    private final LoginAttemptService attempts;
    private final String dummyHash;

    public AuthService(UserRepository users, AdminRepository admins, PasswordEncoder encoder,
                       LoginAttemptService attempts) {
        this.users = users;
        this.admins = admins;
        this.encoder = encoder;
        this.attempts = attempts;
        // Used to spend the same time hashing when an email does not exist (avoids revealing which emails exist).
        this.dummyHash = encoder.encode("not-a-real-password-1");
    }

    public void register(RegisterRequest r) {
        String email = normalizeEmail(r.email());
        if (!r.password().equals(r.confirmPassword())) {
            throw new ApiException(400, "Passwords do not match.", Map.of("confirmPassword", "Passwords do not match."));
        }
        if (users.emailExists(email)) {
            throw new ApiException(409, "An account with this email already exists.",
                    Map.of("email", "An account with this email already exists."));
        }
        users.insert(r.name().trim(), email, r.phone().trim(), encoder.encode(r.password()),
                r.address().trim(), r.area().trim(), LocalDateTime.now());
        log.info("New citizen account registered");
    }

    public SessionUser loginUser(String emailInput, String password) {
        String email = normalizeEmail(emailInput);
        String key = "user:" + email;
        attempts.checkAllowed(key);
        Optional<User> found = users.findByEmail(email);
        boolean passwordOk = encoder.matches(password, found.map(User::passwordHash).orElse(dummyHash));
        if (found.isEmpty() || !passwordOk) {
            attempts.recordFailure(key);
            throw ApiException.unauthorized("Incorrect email or password.");
        }
        attempts.clear(key);
        User user = found.get();
        return new SessionUser(user.id(), user.name(), "USER", null);
    }

    public SessionUser loginAdmin(String emailInput, String password) {
        String email = normalizeEmail(emailInput);
        String key = "admin:" + email;
        attempts.checkAllowed(key);
        Optional<Admin> found = admins.findByEmail(email);
        boolean passwordOk = encoder.matches(password, found.map(Admin::passwordHash).orElse(dummyHash));
        if (found.isEmpty() || !passwordOk) {
            attempts.recordFailure(key);
            log.warn("Failed staff login attempt");
            throw ApiException.unauthorized("Incorrect email or password.");
        }
        attempts.clear(key);
        Admin admin = found.get();
        log.info("Staff login: adminId={}", admin.id());
        return new SessionUser(admin.id(), admin.name(), "ADMIN", admin.role());
    }

    /**
     * Prototype password reset: the citizen proves who they are with their registered email AND mobile number.
     * A production system would send a one-time link or OTP by email/SMS instead (listed as future work).
     */
    public void resetPassword(ForgotPasswordRequest r) {
        String email = normalizeEmail(r.email());
        String key = "reset:" + email;
        attempts.checkAllowed(key);
        if (!r.newPassword().equals(r.confirmPassword())) {
            throw new ApiException(400, "Passwords do not match.", Map.of("confirmPassword", "Passwords do not match."));
        }
        Optional<User> found = users.findByEmail(email);
        if (found.isEmpty() || !found.get().phone().equals(r.phone().trim())) {
            attempts.recordFailure(key);
            throw ApiException.badRequest("We could not verify those details. Check your email and mobile number.");
        }
        attempts.clear(key);
        users.updatePassword(found.get().id(), encoder.encode(r.newPassword()), LocalDateTime.now());
        log.info("A citizen reset their password");
    }

    static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
