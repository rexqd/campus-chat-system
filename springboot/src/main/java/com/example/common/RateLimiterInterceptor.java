package com.example.common;

import cn.hutool.json.JSONUtil;
import com.revinate.guava.util.concurrent.RateLimiter;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 按客户端 IP 非阻塞限流，避免慢请求占满 Tomcat 线程。 */
@Component
public class RateLimiterInterceptor implements HandlerInterceptor {
    private static final int MAX_TRACKED_CLIENTS = 10000;
    private static final Map<String, RateLimiter> GENERAL_LIMITERS = new ConcurrentHashMap<>();
    private static final Map<String, RateLimiter> LOGIN_LIMITERS = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String client = request.getRemoteAddr();
        boolean login = "/user/login".equals(request.getRequestURI());
        Map<String, RateLimiter> limiters = login ? LOGIN_LIMITERS : GENERAL_LIMITERS;
        if (limiters.size() > MAX_TRACKED_CLIENTS) {
            limiters.clear();
        }
        RateLimiter limiter = limiters.computeIfAbsent(client, ignored -> RateLimiter.create(login ? 1.0 : 30.0));
        if (limiter.tryAcquire()) {
            return true;
        }
        response.setStatus(429);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(JSONUtil.toJsonStr(Result.error("请求过于频繁，请稍后重试")));
        return false;
    }
}
