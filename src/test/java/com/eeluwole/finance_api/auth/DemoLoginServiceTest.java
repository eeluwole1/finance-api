package com.eeluwole.finance_api.auth;

import com.eeluwole.finance_api.auth.dto.AuthResponse;
import com.eeluwole.finance_api.common.ForbiddenException;
import com.eeluwole.finance_api.common.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemoLoginServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtUtil jwtUtil;

    private User demoUser(String email, User.Role role) {
        User user = new User();
        user.setEmail(email);
        user.setFirstName("Morgan");
        user.setLastName("Lee");
        user.setRole(role);
        user.setDemo(true);
        return user;
    }

    @Test
    void staff_returnsTokenForDemoAdjuster() {
        when(userRepository.findByEmail(DemoLoginService.STAFF_EMAIL))
                .thenReturn(Optional.of(demoUser(DemoLoginService.STAFF_EMAIL, User.Role.ADMIN)));
        when(jwtUtil.generateToken(DemoLoginService.STAFF_EMAIL)).thenReturn("token");

        AuthResponse result = new DemoLoginService(userRepository, jwtUtil, true).login("staff");

        assertThat(result.getToken()).isEqualTo("token");
        assertThat(result.getRole()).isEqualTo("ADMIN");
    }

    @Test
    void disabled_isForbidden() {
        assertThatThrownBy(() -> new DemoLoginService(userRepository, jwtUtil, false).login("customer"))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(userRepository);
    }

    @Test
    void nonDemoAccount_isNeverSignedIn() {
        User real = demoUser(DemoLoginService.CUSTOMER_EMAIL, User.Role.USER);
        real.setDemo(false);
        when(userRepository.findByEmail(DemoLoginService.CUSTOMER_EMAIL)).thenReturn(Optional.of(real));

        assertThatThrownBy(() -> new DemoLoginService(userRepository, jwtUtil, true).login("customer"))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void unknownAccount_throwsNotFound() {
        assertThatThrownBy(() -> new DemoLoginService(userRepository, jwtUtil, true).login("admin"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
