package com.smartbite.security;

import com.smartbite.config.ApiException;
import com.smartbite.model.User;
import com.smartbite.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {
    private final UserRepository users;
    public CurrentUser(UserRepository users) { this.users = users; }

    public User get(Authentication a) {
        if (a == null || a instanceof AnonymousAuthenticationToken) throw new ApiException(401, "Please log in");
        return users.findByEmailIgnoreCase(a.getName()).orElseThrow(() -> new ApiException(401, "Please log in"));
    }
}
