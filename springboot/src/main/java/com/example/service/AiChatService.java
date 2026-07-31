package com.example.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * AI聊天服务 - 支持多个AI服务商
 */
@Service
public class AiChatService {
    private static final Logger log = LoggerFactory.getLogger(AiChatService.class);
    private static final int MAX_CONTEXT_SESSIONS = 1000;

    @Value("${ai.provider:baidu}")
    private String provider;

    @Value("${ai.baidu.api-key:}")
    private String baiduApiKey;

    @Value("${ai.baidu.model:ernie-3.5-8k-preview}")
    private String baiduModel;

    @Value("${ai.baidu.api-url:https://qianfan.baidubce.com/v2/chat/completions}")
    private String baiduApiUrl;

    @Value("${ai.zhipu.api-key:}")
    private String zhipuApiKey;

    @Value("${ai.zhipu.model:glm-4-flash}")
    private String zhipuModel;

    @Value("${ai.zhipu.api-url:https://open.bigmodel.cn/api/paas/v4/chat/completions}")
    private String zhipuApiUrl;

    @Value("${ai.qwen.api-key:}")
    private String qwenApiKey;

    @Value("${ai.qwen.model:qwen-turbo}")
    private String qwenModel;

    @Value("${ai.qwen.api-url:https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation}")
    private String qwenApiUrl;

    @Value("${ai.context.max-messages:12}")
    private int maxContextMessages;

    // 内存会话上下文：sessionKey -> 历史消息（role/content）
    private final ConcurrentHashMap<String, Deque<Map<String, String>>> contextStore = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> contextAccess = new ConcurrentHashMap<>();

    /**
     * 与AI对话
     * @param message 用户消息
     * @return AI回复
     */
    public String chat(String message) {
        return chat("default", message);
    }

    /**
     * 与AI对话（支持会话上下文）
     * @param sessionKey 会话标识（建议：single:用户名 或 group:群ID:用户名）
     * @param message 用户消息
     * @return AI回复
     */
    public String chat(String sessionKey, String message) {
        try {
            String normalizedSessionKey = normalizeSessionKey(sessionKey);
            List<Map<String, String>> messages = buildMessagesWithContext(normalizedSessionKey, message);

            // 根据配置选择AI服务商
            String reply;
            switch (provider.toLowerCase()) {
                case "zhipu":
                    reply = chatWithZhipu(messages);
                    break;
                case "qwen":
                    reply = chatWithQwen(messages);
                    break;
                case "baidu":
                default:
                    reply = chatWithBaidu(messages);
                    break;
            }

            appendContext(normalizedSessionKey, "user", message);
            appendContext(normalizedSessionKey, "assistant", reply);
            return reply;
        } catch (Exception e) {
            log.error("AI conversation failed", e);
            return "抱歉，我遇到了一些问题，请稍后再试。";
        }
    }

    /**
     * 使用智谱AI
     */
    private String chatWithZhipu(List<Map<String, String>> messages) {
        try {
            if (zhipuApiKey == null || zhipuApiKey.trim().isEmpty() || zhipuApiKey.equals("your_zhipu_api_key_here")) {
                log.warn("Zhipu AI key is not configured");
                return "抱歉，AI服务未配置，请联系管理员配置API密钥。";
            }
            
            // 构建请求参数
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("messages", messages);
            requestBody.put("model", zhipuModel);
            
            log.debug("Calling Zhipu AI");

            // 发送HTTP请求
            HttpResponse response = HttpRequest.post(zhipuApiUrl)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + zhipuApiKey)
                    .body(JSONUtil.toJsonStr(requestBody))
                    .timeout(30000)
                    .execute();

            log.debug("Zhipu AI response status={}", response.getStatus());

            if (response.isOk()) {
                JSONObject result = JSONUtil.parseObj(response.body());
                
                // 解析回复 - OpenAI兼容格式
                if (result.containsKey("choices")) {
                    String content = result.getByPath("choices[0].message.content", String.class);
                    if (content != null && !content.isEmpty()) {
                        return content;
                    }
                }
                
                log.warn("Unexpected Zhipu AI response format");
                return "抱歉，我暂时无法理解您的问题。";
            } else {
                return handleHttpError(response);
            }
        } catch (Exception e) {
            log.error("Zhipu AI request failed", e);
            return "抱歉，我遇到了一些问题，请稍后再试。";
        }
    }

    /**
     * 使用阿里通义千问
     */
    private String chatWithQwen(List<Map<String, String>> messages) {
        // TODO: 实现阿里通义千问接口
        return "通义千问接口尚未实现，请使用智谱AI。";
    }

    /**
     * 使用百度文心一言
     */
    private String chatWithBaidu(List<Map<String, String>> messages) {
        try {
            if (baiduApiKey == null || baiduApiKey.trim().isEmpty()) {
                log.warn("Baidu AI key is not configured");
                return "抱歉，AI服务未配置。";
            }
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("messages", messages);
            requestBody.put("model", baiduModel);
            requestBody.put("stream", false);

            log.debug("Calling Baidu AI");

            HttpResponse response = HttpRequest.post(baiduApiUrl)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + baiduApiKey)
                    .body(JSONUtil.toJsonStr(requestBody))
                    .timeout(30000)
                    .execute();

            log.debug("Baidu AI response status={}", response.getStatus());

            if (response.isOk()) {
                JSONObject result = JSONUtil.parseObj(response.body());
                
                if (result.containsKey("error_code") || result.containsKey("error_msg")) {
                    int errorCode = result.getInt("error_code", -1);
                    String errorMsg = result.getStr("error_msg", "Unknown error");
                    log.warn("Baidu AI returned error code={}", errorCode);
                    return "抱歉，AI服务暂时不可用。";
                }
                
                // 提取AI回复
                if (result.containsKey("result")) {
                    return result.getStr("result");
                } else if (result.containsKey("choices")) {
                    String content = result.getByPath("choices[0].message.content", String.class);
                    if (content != null && !content.isEmpty()) {
                        return content;
                    }
                }
                
                log.warn("Unexpected Baidu AI response format");
                return "抱歉，我暂时无法理解您的问题。";
            } else {
                return handleHttpError(response);
            }
        } catch (Exception e) {
            log.error("Baidu AI request failed", e);
            return "抱歉，我遇到了一些问题，请稍后再试。";
        }
    }

    /**
     * 处理HTTP错误
     */
    private String handleHttpError(HttpResponse response) {
        int statusCode = response.getStatus();
        String errorMsg = "";
        
        if (statusCode == 429) {
            errorMsg = "抱歉，API调用次数已达到限制，请稍后再试。";
            log.warn("AI provider rate limited the request");
        } else if (statusCode == 401 || statusCode == 403) {
            errorMsg = "抱歉，API认证失败，请检查配置。";
            log.warn("AI provider rejected authentication");
        } else {
            errorMsg = "抱歉，AI服务暂时不可用，请稍后再试。(错误码: " + statusCode + ")";
            log.warn("AI provider request failed, status={}", statusCode);
        }
        
        return errorMsg;
    }


    /**
     * 清理@符号和用户名，提取纯问题
     */
    public String extractQuestion(String content) {
        if (content == null) return "";
        
        // 移除HTML标签
        content = content.replaceAll("<[^>]+>", "");
        
        // 移除@AI助手
        content = content.replaceAll("@AI助手", "").trim();
        
        // 移除多余空格
        content = content.replaceAll("\\s+", " ").trim();
        
        return content;
    }

    private String normalizeSessionKey(String sessionKey) {
        if (sessionKey == null || sessionKey.trim().isEmpty()) {
            return "default";
        }
        String normalized = sessionKey.trim();
        cleanupContexts(normalized);
        contextAccess.put(normalized, System.currentTimeMillis());
        return normalized;
    }

    private List<Map<String, String>> buildMessagesWithContext(String sessionKey, String currentMessage) {
        List<Map<String, String>> messages = new ArrayList<>();
        Deque<Map<String, String>> context = contextStore.get(sessionKey);
        if (context != null && !context.isEmpty()) {
            synchronized (context) {
                messages.addAll(new ArrayList<>(context));
            }
        }

        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", currentMessage);
        messages.add(userMessage);
        return messages;
    }

    private void appendContext(String sessionKey, String role, String content) {
        if (content == null || content.trim().isEmpty()) {
            return;
        }
        Deque<Map<String, String>> context = contextStore.computeIfAbsent(sessionKey, k -> new ConcurrentLinkedDeque<>());
        Map<String, String> item = new HashMap<>();
        item.put("role", role);
        item.put("content", content);
        synchronized (context) {
            context.addLast(item);
            // 保留最近N条上下文，避免内存无限增长
            while (context.size() > maxContextMessages) {
                context.pollFirst();
            }
        }
    }

    private void cleanupContexts(String incomingKey) {
        long expireBefore = System.currentTimeMillis() - 2 * 60 * 60 * 1000L;
        contextAccess.forEach((key, lastAccess) -> {
            if (lastAccess < expireBefore) {
                contextAccess.remove(key);
                contextStore.remove(key);
            }
        });
        if (!contextStore.containsKey(incomingKey) && contextStore.size() >= MAX_CONTEXT_SESSIONS) {
            String oldestKey = null;
            long oldest = Long.MAX_VALUE;
            for (Map.Entry<String, Long> entry : contextAccess.entrySet()) {
                if (entry.getValue() < oldest) {
                    oldest = entry.getValue();
                    oldestKey = entry.getKey();
                }
            }
            if (oldestKey != null) {
                contextAccess.remove(oldestKey);
                contextStore.remove(oldestKey);
            }
        }
    }
}
