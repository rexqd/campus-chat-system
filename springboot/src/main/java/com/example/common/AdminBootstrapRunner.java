package com.example.common;

import com.example.entity.User;
import com.example.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/** 可选的首次管理员初始化；凭据只从环境变量读取，不在仓库中保存默认密码。 */
@Component
public class AdminBootstrapRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    @Resource
    private UserService userService;

    @Value("${app.bootstrap.admin-username:}")
    private String username;

    @Value("${app.bootstrap.admin-password:}")
    private String password;

    @Override
    public void run(String... args) {
        if (isBlank(username) && isBlank(password)) {
            return;
        }
        if (isBlank(username) || isBlank(password)) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_USERNAME 和 BOOTSTRAP_ADMIN_PASSWORD 必须同时设置");
        }

        String normalizedUsername = username.trim();
        User existing = userService.findByName(normalizedUsername);
        if (existing != null) {
            if (!"ADMIN".equalsIgnoreCase(existing.getRole())) {
                log.warn("Bootstrap admin username already belongs to a non-admin account: {}", normalizedUsername);
            }
            return;
        }

        User admin = new User();
        admin.setName(normalizedUsername);
        admin.setPassword(password);
        admin.setRole("ADMIN");
        admin.setStatus("OFFLINE");
        userService.add(admin);
        log.info("Bootstrap administrator created: {}. Remove bootstrap credentials after first startup.", normalizedUsername);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
