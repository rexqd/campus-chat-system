package com.example.service;

import com.example.entity.User;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 用短期、一次性票据代替 WebSocket URL 中的长期 JWT。 */
@Service
public class WebSocketTicketService {
    private static final long TICKET_TTL_MS = 30_000L;
    private static final int MAX_TICKETS = 10_000;
    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();

    @Resource
    private UserService userService;

    public String issue(User user) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Authenticated user required");
        }
        cleanup();
        String value = UUID.randomUUID().toString().replace("-", "");
        tickets.put(value, new Ticket(user.getId(), System.currentTimeMillis() + TICKET_TTL_MS));
        return value;
    }

    public User consume(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        Ticket ticket = tickets.remove(value);
        if (ticket == null || ticket.expiresAt < System.currentTimeMillis()) {
            return null;
        }
        return userService.findById(ticket.userId);
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        tickets.entrySet().removeIf(entry -> entry.getValue().expiresAt < now);
        if (tickets.size() > MAX_TICKETS) {
            tickets.clear();
        }
    }

    private static final class Ticket {
        private final Integer userId;
        private final long expiresAt;

        private Ticket(Integer userId, long expiresAt) {
            this.userId = userId;
            this.expiresAt = expiresAt;
        }
    }
}
