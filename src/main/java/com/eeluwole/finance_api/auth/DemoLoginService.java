package com.eeluwole.finance_api.auth;

import com.eeluwole.finance_api.auth.dto.AuthResponse;
import com.eeluwole.finance_api.common.ForbiddenException;
import com.eeluwole.finance_api.common.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * One-click sign-in for the website's "Try as a customer / Try as staff"
 * buttons. It only ever signs in the two seeded demo accounts, which can't
 * delete anything, and it can be switched off with DEMO_ENABLED=false.
 */
@Service
public class DemoLoginService {

    public static final String CUSTOMER_EMAIL = "customer@demo.priscytrust.com";
    public static final String STAFF_EMAIL = "adjuster@demo.priscytrust.com";

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final boolean enabled;

    public DemoLoginService(UserRepository userRepository, JwtUtil jwtUtil,
            @Value("${demo.enabled:false}") boolean enabled) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.enabled = enabled;
    }

    public AuthResponse login(String who) {
        if (!enabled) {
            throw new ForbiddenException("Demo sign-in is turned off.");
        }
        String email = switch (who == null ? "" : who.toLowerCase()) {
            case "customer" -> CUSTOMER_EMAIL;
            case "staff" -> STAFF_EMAIL;
            default -> throw new ResourceNotFoundException("Unknown demo account: " + who);
        };
        User user = userRepository.findByEmail(email)
                .filter(User::isDemo)
                .orElseThrow(() -> new ResourceNotFoundException("The demo account isn't set up yet."));
        String token = jwtUtil.generateToken(user.getEmail());
        return new AuthResponse(token, user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole().name());
    }
}
