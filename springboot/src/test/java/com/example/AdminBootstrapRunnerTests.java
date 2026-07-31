package com.example;

import com.example.common.AdminBootstrapRunner;
import com.example.entity.User;
import com.example.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminBootstrapRunnerTests {

    @Test
    void createsAdminOnlyFromCompleteBootstrapConfiguration() {
        UserService userService = mock(UserService.class);
        when(userService.findByName("admin")).thenReturn(null);
        AdminBootstrapRunner runner = runner(userService, " admin ", "StrongPass123");

        runner.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).add(captor.capture());
        assertEquals("admin", captor.getValue().getName());
        assertEquals("StrongPass123", captor.getValue().getPassword());
        assertEquals("ADMIN", captor.getValue().getRole());
    }

    @Test
    void skipsBootstrapWhenBothValuesAreBlank() {
        UserService userService = mock(UserService.class);
        AdminBootstrapRunner runner = runner(userService, "", "");

        runner.run();

        verify(userService, never()).findByName(anyString());
    }

    @Test
    void rejectsPartialBootstrapConfiguration() {
        AdminBootstrapRunner runner = runner(mock(UserService.class), "admin", "");
        assertThrows(IllegalStateException.class, runner::run);
    }

    private AdminBootstrapRunner runner(UserService userService, String username, String password) {
        AdminBootstrapRunner runner = new AdminBootstrapRunner();
        ReflectionTestUtils.setField(runner, "userService", userService);
        ReflectionTestUtils.setField(runner, "username", username);
        ReflectionTestUtils.setField(runner, "password", password);
        return runner;
    }
}
