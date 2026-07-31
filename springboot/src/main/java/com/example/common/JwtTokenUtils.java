package com.example.common;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.example.entity.User;
import com.example.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.Cookie;
import java.util.Date;

@Component
public class JwtTokenUtils {

    public static final String CURRENT_USER_ATTRIBUTE = JwtTokenUtils.class.getName() + ".CURRENT_USER";
    public static final String AUTH_COOKIE_NAME = "CHAT_AUTH";

    private static UserService staticUserService;
    private static final Logger log = LoggerFactory.getLogger(JwtTokenUtils.class);

    @Resource
    private UserService userService;

    @PostConstruct
    public void setUserService() {
        staticUserService = userService;
    }

    /**
     * 生成token
     */
    public static String genToken(String userId, String password) {
        return JWT.create().withAudience(userId) // 将 userId 保存到 token 里面,作为载荷
                .withExpiresAt(DateUtil.offsetHour(new Date(), 2)) // 2小时后token过期
                .sign(Algorithm.HMAC256(password)); // 以 password 作为 token 的密钥
    }

    /**
     * 获取当前登录的用户信息
     */
    public static User getCurrentUser() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return null;
            }
            HttpServletRequest request = attributes.getRequest();
            Object currentUser = request.getAttribute(CURRENT_USER_ATTRIBUTE);
            if (currentUser instanceof User) {
                return (User) currentUser;
            }
            String token = extractToken(request);
            if (StrUtil.isBlank(token)) {
                return null;
            }
            User user = verifyAndGetUser(token);
            request.setAttribute(CURRENT_USER_ATTRIBUTE, user);
            return user;
        } catch (Exception e) {
            log.warn("Unable to resolve the authenticated user: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    /** Cookie 为新客户端主路径，请求头保留用于兼容旧客户端和非浏览器调用。 */
    public static String extractToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (AUTH_COOKIE_NAME.equals(cookie.getName()) && StrUtil.isNotBlank(cookie.getValue())) {
                    return cookie.getValue();
                }
            }
        }
        String token = request.getHeader("token");
        if (StrUtil.isBlank(token)) {
            String authorization = request.getHeader("Authorization");
            if (StrUtil.isNotBlank(authorization) && authorization.startsWith("Bearer ")) {
                token = authorization.substring(7);
            }
        }
        return token;
    }

    /**
     * 完整验证 JWT，并返回对应用户。WebSocket 握手也复用此逻辑。
     */
    public static User verifyAndGetUser(String token) {
        if (StrUtil.isBlank(token) || staticUserService == null) {
            return null;
        }
        try {
            String userId = JWT.decode(token).getAudience().get(0);
            User user = staticUserService.findById(Integer.valueOf(userId));
            if (user == null || StrUtil.isBlank(user.getPassword())) {
                return null;
            }
            JWTVerifier verifier = JWT.require(Algorithm.HMAC256(user.getPassword())).build();
            verifier.verify(token);
            return user;
        } catch (Exception e) {
            log.warn("JWT verification failed");
            return null;
        }
    }
}
