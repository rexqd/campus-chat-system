package com.example;

import com.example.entity.User;
import com.example.service.UserService;
import com.example.service.WebSocketTicketService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketTicketServiceTests {
    @Mock
    private UserService userService;
    @InjectMocks
    private WebSocketTicketService ticketService;

    @Test
    void ticketCanOnlyBeConsumedOnce() {
        User user = new User();
        user.setId(9);
        when(userService.findById(9)).thenReturn(user);

        String ticket = ticketService.issue(user);

        assertEquals(user, ticketService.consume(ticket));
        assertNull(ticketService.consume(ticket));
    }
}
