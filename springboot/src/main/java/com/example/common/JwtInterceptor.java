package com.example.common;

import cn.hutool.json.JSONUtil;
import com.example.entity.User;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * jwt拦截器
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 1. 从http请求的header中获取token
        String token = JwtTokenUtils.extractToken(request);
        // 2. 开始执行认证
        if (token == null || token.trim().isEmpty()) {
            return reject(response, "无token，请重新登录");
        }
        User user = JwtTokenUtils.verifyAndGetUser(token);
        if (user == null) {
            return reject(response, "token验证失败，请重新登录");
        }
        request.setAttribute(JwtTokenUtils.CURRENT_USER_ATTRIBUTE, user);
        return true;
    }

    private boolean reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(JSONUtil.toJsonStr(Result.error(message)));
        return false;
    }
}
