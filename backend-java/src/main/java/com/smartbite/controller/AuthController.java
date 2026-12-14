package com.smartbite.controller;

import com.smartbite.config.ApiException;
import com.smartbite.dto.Dtos.*;
import com.smartbite.model.FitnessProfile;
import com.smartbite.model.User;
import com.smartbite.repository.FitnessProfileRepository;
import com.smartbite.repository.UserRepository;
import com.smartbite.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final FitnessProfileRepository profiles;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final CurrentUser current;

    public AuthController(UserRepository users, FitnessProfileRepository profiles, PasswordEncoder encoder,
                          AuthenticationManager authManager, CurrentUser current) {
        this.users = users; this.profiles = profiles; this.encoder = encoder;
        this.authManager = authManager; this.current = current;
    }

    public static final Set<String> ACTIVITY = Set.of("sedentary", "light", "moderate", "active", "very_active");
    public static final Set<String> GOALS = Set.of("weight_loss", "weight_gain", "muscle_building", "maintenance", "general_fitness");
    public static final Set<String> PREFS = Set.of("vegetarian", "non_vegetarian", "vegan", "eggetarian");

    private static void need(String v, String label) {
        if (v == null || v.isBlank()) throw new ApiException(400, label + " is required");
    }

    private User newUser(String name, String email, String phone, String pw, String confirm, String address, String role) {
        need(name, "Full name"); need(email, "Email"); need(phone, "Phone number"); need(pw, "Password"); need(address, "Delivery address");
        email = email.trim().toLowerCase();
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new ApiException(400, "Enter a valid email address");
        if (!phone.trim().matches("^[0-9+\\- ]{7,15}$")) throw new ApiException(400, "Enter a valid phone number");
        if (pw.length() < 8) throw new ApiException(400, "Password must be at least 8 characters");
        if (!pw.equals(confirm)) throw new ApiException(400, "Passwords do not match");
        if (users.existsByEmailIgnoreCase(email)) throw new ApiException(409, "This email is already registered");
        User u = new User();
        u.fullName = name.trim(); u.email = email; u.phone = phone.trim();
        u.passwordHash = encoder.encode(pw); u.role = role; u.address = address.trim();
        return u;
    }

    @PostMapping("/register/regular")
    @Transactional
    public Map<String, String> registerRegular(@RequestBody RegularRegister r) {
        users.save(newUser(r.fullName(), r.email(), r.phone(), r.password(), r.confirmPassword(), r.address(), "USER"));
        return Map.of("message", "Registration successful. Please log in.");
    }

    @PostMapping("/register/fitness")
    @Transactional
    public Map<String, String> registerFitness(@RequestBody FitnessRegister r) {
        User u = newUser(r.fullName(), r.email(), r.phone(), r.password(), r.confirmPassword(), r.address(), "FITNESS");
        FitnessProfile p = new FitnessProfile();
        applyProfile(p, r.age(), r.heightCm(), r.weightKg(), r.gender(), r.activity(), r.goal(), r.preference(), r.allergies());
        users.save(u);
        p.user = u;
        profiles.save(p);
        return Map.of("message", "Fitness account created. Please log in.");
    }

    /** Shared validation for registration and profile update. */
    public static void applyProfile(FitnessProfile p, Integer age, Double h, Double w, String gender, String activity,
                                    String goal, String pref, String allergies) {
        if (age == null || age < 10 || age > 100) throw new ApiException(400, "Age must be between 10 and 100");
        if (h == null || h < 100 || h > 250) throw new ApiException(400, "Height must be between 100 and 250 cm");
        if (w == null || w < 20 || w > 400) throw new ApiException(400, "Weight must be between 20 and 400 kg");
        if (!ACTIVITY.contains(activity)) throw new ApiException(400, "Choose an activity level");
        if (!GOALS.contains(goal)) throw new ApiException(400, "Choose a fitness goal");
        if (!PREFS.contains(pref)) throw new ApiException(400, "Choose a food preference");
        p.age = age; p.heightCm = h; p.weightKg = w;
        p.gender = (gender == null || gender.isBlank()) ? null : gender.toLowerCase();
        p.activity = activity; p.goal = goal; p.preference = pref;
        p.allergies = allergies == null ? "" : allergies.trim();
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Login body, HttpServletRequest req, HttpServletResponse res) {
        if (body.email() == null || body.password() == null) throw new ApiException(400, "Email and password are required");
        try {
            Authentication auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(body.email().trim().toLowerCase(), body.password()));
            if (req.getSession(false) != null) req.changeSessionId();   // prevent session fixation
            SecurityContext ctx = SecurityContextHolder.createEmptyContext();
            ctx.setAuthentication(auth);
            SecurityContextHolder.setContext(ctx);
            new HttpSessionSecurityContextRepository().saveContext(ctx, req, res);
            return me(auth);
        } catch (AuthenticationException e) {
            throw new ApiException(401, "Invalid email or password");
        }
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) s.invalidate();
        SecurityContextHolder.clearContext();
        return Map.of("message", "Logged out");
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        User u = current.get(auth);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.id); m.put("fullName", u.fullName); m.put("email", u.email);
        m.put("phone", u.phone); m.put("role", u.role); m.put("address", u.address);
        if ("FITNESS".equals(u.role)) profiles.findByUser(u).ifPresent(p -> m.put("allergies", p.allergies));
        return m;
    }

    @PutMapping("/address")
    public Map<String, String> updateAddress(Authentication auth, @RequestBody Map<String, String> body) {
        User u = current.get(auth);
        need(body.get("address"), "Address");
        u.address = body.get("address").trim();
        users.save(u);
        return Map.of("message", "Address updated");
    }
}
