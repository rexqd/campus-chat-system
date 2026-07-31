package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.User;
import com.example.service.WebSocketTicketService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/ws")
public class WebSocketTicketController {
    @Resource
    private WebSocketTicketService ticketService;

    @PostMapping("/ticket")
    public Result issueTicket() {
        User currentUser = JwtTokenUtils.getCurrentUser();
        return Result.success(ticketService.issue(currentUser));
    }
}
