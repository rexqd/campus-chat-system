package com.example.controller;

import com.example.common.Result;
import com.example.common.JwtTokenUtils;
import com.example.entity.User;
import com.example.service.AiChatService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * AI聊天接口
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private AiChatService aiChatService;

    /**
     * AI聊天接口
     * @param params 包含message字段
     * @return AI回复
     */
    @PostMapping("/chat")
    public Result chat(@RequestBody Map<String, String> params) {
        try {
            String message = params.get("message");
            User currentUser = JwtTokenUtils.getCurrentUser();
            String sessionKey = "single:user:" + currentUser.getId();
            if (message == null || message.trim().isEmpty()) {
                return Result.error("消息不能为空");
            }
            
            // 提取纯问题（去除@符号等）
            String question = aiChatService.extractQuestion(message);
            
            // 调用AI服务
            String reply = aiChatService.chat(sessionKey, question);
            
            return Result.success(reply);
        } catch (Exception e) {
            return Result.error("AI服务暂时不可用");
        }
    }
}
