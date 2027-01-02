package com.project.Lab.Resource.Utilization.Platform.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;

import com.project.Lab.Resource.Utilization.Platform.dto.AuthResponse;
import com.project.Lab.Resource.Utilization.Platform.dto.GoogleLoginRequest;
import com.project.Lab.Resource.Utilization.Platform.dto.LoginRequest;
import com.project.Lab.Resource.Utilization.Platform.dto.RegisterRequest;

import com.project.Lab.Resource.Utilization.Platform.entity.Institution;
import com.project.Lab.Resource.Utilization.Platform.entity.Role;
import com.project.Lab.Resource.Utilization.Platform.entity.User;

import com.project.Lab.Resource.Utilization.Platform.repository.InstitutionRepository;
import com.project.Lab.Resource.Utilization.Platform.repository.RoleRepository;
import com.project.Lab.Resource.Utilization.Platform.repository.UserRepository;

import com.project.Lab.Resource.Utilization.Platform.security.JwtService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private GoogleTokenService googleTokenService;


    @Value("${labgrid.demo.enabled:false}")
    private boolean demoEnabled;

    // Per-account throttling. For multi-instance production deployments, back this
    // with a shared Redis/database counter so requests cannot evade limits by load balancing.
    private static final int MAX_LOGIN_FAILURES = 5;
    private static final long LOGIN_LOCK_MILLIS = 15 * 60 * 1000L;
    private final ConcurrentHashMap<String, LoginAttempt> loginAttempts = new ConcurrentHashMap<>();

    private static final class LoginAttempt {
        private int failures;
        private long lockedUntil;
    }

    private void checkLoginThrottle(String email) {
        LoginAttempt attempt = loginAttempts.get(email);
        if (attempt != null && attempt.lockedUntil > System.currentTimeMillis()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts. Try again later.");
        }
    }

    private void recordLoginFailure(String email) {
        long now = System.currentTimeMillis();
        loginAttempts.compute(email, (key, current) -> {
            LoginAttempt attempt = current == null ? new LoginAttempt() : current;
            if (attempt.lockedUntil > 0 && attempt.lockedUntil <= now) {
                attempt.failures = 0;
                attempt.lockedUntil = 0;
            }
            attempt.failures++;
            if (attempt.failures >= MAX_LOGIN_FAILURES) attempt.lockedUntil = now + LOGIN_LOCK_MILLIS;
            return attempt;
        });
    }

    // ==========================================================
    // REGISTER
    // ==========================================================

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!demoEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Public registration is disabled");
        if (request.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 bytes");
        String email = request.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (userRepository.findByEmail(email).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        String requestedRole = request.getRequestedRole() == null ? "STUDENT" : request.getRequestedRole();
        if (!java.util.Set.of("STUDENT", "RESEARCHER", "LAB_TECHNICIAN", "LAB_MANAGER",
                "DEPARTMENT_HEAD", "INSTITUTION_ADMIN", "SYSTEM_ADMIN").contains(requestedRole))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid account role");
        boolean needsApproval = !java.util.Set.of("STUDENT", "RESEARCHER").contains(requestedRole);
        Role role = roleRepository.findByRoleName(needsApproval ? "STUDENT" : requestedRole).orElseThrow();
        if (needsApproval && roleRepository.findByRoleName(requestedRole).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Requested role is unavailable");
        Institution institution = institutionRepository.findByNameIgnoreCase("LabGrid Demo Institute").orElseThrow();
        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setName(user.getFirstName() + " " + user.getLastName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setInstitutionId(institution.getInstitutionId());
        user.setRole(role);
        user.setRequestedRole(needsApproval ? requestedRole : null);
        user.setIsActive(true);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);
        return new AuthResponse(jwtService.generateToken(Map.of("role", role.getRoleName()), email),
                needsApproval ? "Account created. Role request pending approval." : "Registration successful", role.getRoleName());
    }

    // ==========================================================
    // LOGIN
    // ==========================================================

    public AuthResponse login(LoginRequest request) {
        String email = request == null || request.getEmail() == null
                ? "" : request.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (email.isBlank() || request.getPassword() == null) {
            throw new BadCredentialsException("Invalid Email or Password");
        }
        checkLoginThrottle(email);

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getIsActive()) ||
                user.getPassword() == null ||
                !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            recordLoginFailure(email);
            throw new BadCredentialsException("Invalid Email or Password");
        }

        loginAttempts.remove(email);
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", user.getRole().getRoleName());
        String token = jwtService.generateToken(claims, user.getEmail());
        return new AuthResponse(token, "Login Successful", user.getRole().getRoleName());
    }

    // ==========================================================
    // GOOGLE LOGIN
    // ==========================================================

    public AuthResponse googleLogin(
            GoogleLoginRequest request
    ) {

        // ------------------------------------------------------
        // VALIDATE REQUEST
        // ------------------------------------------------------

        if (request == null ||
                request.getCredential() == null ||
                request.getCredential().trim().isEmpty()) {

            throw new BadCredentialsException(
                    "Google credential is required"
            );
        }


        // ------------------------------------------------------
        // VERIFY GOOGLE ID TOKEN
        // ------------------------------------------------------

        GoogleIdToken.Payload payload =
                googleTokenService.verifyToken(
                        request.getCredential().trim()
                );


        // ------------------------------------------------------
        // GET VERIFIED GOOGLE INFORMATION
        // ------------------------------------------------------

        String googleId =
                payload.getSubject();

        String email =
                payload.getEmail();

        String name =
                (String) payload.get("name");

        String firstName =
                (String) payload.get("given_name");

        String lastName =
                (String) payload.get("family_name");


        if (googleId == null ||
                googleId.isBlank() ||
                email == null ||
                email.isBlank()) {

            throw new BadCredentialsException(
                    "Invalid Google account information"
            );
        }

        email = email.trim().toLowerCase();


        // ------------------------------------------------------
        // FIND USER USING GOOGLE ID
        // ------------------------------------------------------

        User user =
                userRepository.findByGoogleId(
                        googleId
                ).orElse(null);


        // ------------------------------------------------------
        // IF GOOGLE ID NOT FOUND,
        // CHECK EXISTING ACCOUNT USING EMAIL
        // ------------------------------------------------------

        if (user == null) {

            user =
                    userRepository.findByEmail(
                            email
                    ).orElse(null);
        }


        // ------------------------------------------------------
        // EXISTING USER
        // ------------------------------------------------------

        if (user != null) {

            // --------------------------------------------------
            // LINK GOOGLE ACCOUNT
            // --------------------------------------------------

            if (user.getGoogleId() != null && !user.getGoogleId().isBlank() && !user.getGoogleId().equals(googleId)) {
                throw new BadCredentialsException("Google authentication failed");
            }
            if (user.getGoogleId() == null ||
                    user.getGoogleId().isBlank()) {

                user.setGoogleId(googleId);

                userRepository.save(user);
            }


            // --------------------------------------------------
            // CHECK ACCOUNT STATUS
            // --------------------------------------------------

            if (!Boolean.TRUE.equals(
                    user.getIsActive()
            )) {

                throw new BadCredentialsException("Invalid Email or Password");
            }
        }


        // ------------------------------------------------------
        // NEW GOOGLE USER
        // ------------------------------------------------------

        else {

            if (!demoEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Public registration is disabled");
            Role studentRole =
                    roleRepository
                            .findByRoleName("STUDENT")
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "STUDENT role not found"
                                    )
                            );

            user = new User();

            user.setGoogleId(googleId);

            user.setEmail(email);

            user.setFirstName(
                    firstName != null
                            ? firstName
                            : ""
            );

            user.setLastName(
                    lastName != null
                            ? lastName
                            : ""
            );

            user.setName(
                    name != null && !name.isBlank()
                            ? name
                            : email
            );

            /*
             * Google users authenticate through Google.
             * No local password is required.
             */
            user.setPassword(null);

            user.setIsActive(true);

            user.setCreatedAt(
                    LocalDateTime.now()
            );

            user.setRole(studentRole);
            user.setInstitutionId(institutionRepository.findByNameIgnoreCase("LabGrid Demo Institute").orElseThrow().getInstitutionId());

            userRepository.save(user);
        }


        // ------------------------------------------------------
        // GENERATE APPLICATION JWT
        // ------------------------------------------------------

        Map<String, Object> claims =
                new HashMap<>();

        claims.put(
                "role",
                user.getRole().getRoleName()
        );

        String token =
                jwtService.generateToken(
                        claims,
                        user.getEmail()
                );


        // ------------------------------------------------------
        // RESPONSE
        // ------------------------------------------------------

        return new AuthResponse(
                token,
                "Google Login Successful",
                user.getRole().getRoleName()
        );
    }
}