package com.smartwaste.service;

import com.smartwaste.dto.ProfileUpdateRequest;
import com.smartwaste.dto.ProfileView;
import com.smartwaste.exception.ApiException;
import com.smartwaste.model.User;
import com.smartwaste.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public ProfileView getProfile(long userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("Account not found."));
        return toView(u);
    }

    public ProfileView updateProfile(long userId, ProfileUpdateRequest r) {
        users.findById(userId).orElseThrow(() -> ApiException.notFound("Account not found."));
        users.updateProfile(userId, r.name().trim(), r.phone().trim(), r.address().trim(), r.area().trim(),
                LocalDateTime.now());
        return getProfile(userId);
    }

    private static ProfileView toView(User u) {
        return new ProfileView(u.id(), u.name(), u.email(), u.phone(), u.address(), u.area(), u.createdAt());
    }
}
