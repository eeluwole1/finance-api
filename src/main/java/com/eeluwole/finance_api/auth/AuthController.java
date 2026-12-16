package com.eeluwole.finance_api.auth;

import com.eeluwole.finance_api.auth.dto.AuthResponse;
import com.eeluwole.finance_api.auth.dto.LoginRequest;
import com.eeluwole.finance_api.auth.dto.RegisterRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final DemoLoginService demoLoginService;

    public AuthController(AuthService authService, DemoLoginService demoLoginService) {
        this.authService = authService;
        this.demoLoginService = demoLoginService;
    }

    // POST /api/v1/auth/register
    @PostMapping("/register")
    @SecurityRequirements
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    // POST /api/v1/auth/login
    @PostMapping("/login")
    @SecurityRequirements
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    // POST /api/v1/auth/demo/customer or /api/v1/auth/demo/staff
    @PostMapping("/demo/{who}")
    @SecurityRequirements
    public ResponseEntity<AuthResponse> demoLogin(@PathVariable String who) {
        return ResponseEntity.ok(demoLoginService.login(who));
    }
}
