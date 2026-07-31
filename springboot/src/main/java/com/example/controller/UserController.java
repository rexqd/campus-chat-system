package com.example.controller;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.CaptureConfig;
import com.example.common.AuthCookieService;
import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.User;
import com.example.entity.Params;
import com.example.service.UserService;
import com.example.service.ImGroupService;
import com.example.service.ImSingleService;
import com.github.pagehelper.PageInfo;
import com.wf.captcha.utils.CaptchaUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Resource
    private UserService userService;
    
    @Resource
    private ImGroupService imGroupService;
    
    @Resource
    private ImSingleService imSingleService;
    @Resource
    private AuthCookieService authCookieService;

    @PostMapping("/login")
    public Result login(@RequestBody User user, @RequestParam String key, HttpServletRequest request,
                        HttpServletResponse response) {
        String value = CaptureConfig.consume(key);
        if (ObjectUtil.isEmpty(user.getVerCode())) {
            return Result.error("请输入验证码");
        }
        if (value == null || !user.getVerCode().toLowerCase().equals(value)) {
            // 清除session中的验证码
            CaptchaUtil.clear(request);
            return Result.error("验证码不正确");
        }
        User loginUser = userService.login(user);
        authCookieService.write(response, loginUser.getToken());
        loginUser.setToken(null);
        return Result.success(loginUser);
    }

    @PostMapping("/logout")
    public Result logout(HttpServletResponse response) {
        authCookieService.clear(response);
        return Result.success();
    }

    @GetMapping("/me")
    public Result me() {
        User currentUser = JwtTokenUtils.getCurrentUser();
        currentUser.setToken(null);
        return Result.success(currentUser);
    }

    @PostMapping("/password")
    public Result updatePassword(@RequestBody User user) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(currentUser)) {
            return Result.error("token验证失效，请重新登陆");
        }
        userService.updatePassword(currentUser.getId(), user.getPassword(), user.getNewPassword());
        return Result.success();
    }

    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        // 自助注册只能创建学生账号；教师/管理员由管理员后台创建。
        user.setId(null);
        user.setRole("STUDENT");
        userService.add(user);
        return Result.success();
    }

    @PostMapping
    public Result save(@RequestBody User user) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(currentUser)) {
            return Result.error("请先登录");
        }
        if (user.getId() == null) {
            if (!isAdmin(currentUser)) {
                return Result.error("只有管理员可以创建用户");
            }
            userService.add(user);
        } else if (isAdmin(currentUser)) {
            userService.update(user);
        } else if (currentUser.getId().equals(user.getId())) {
            userService.updateProfile(currentUser.getId(), user);
        } else {
            return Result.error("无权修改其他用户");
        }
        return Result.success();
    }

    @GetMapping
    public Result findAll() {
        List<User> list = userService.findAll();
        list.forEach(this::removePrivateProfileFields);
        return Result.success(list);
    }

    @GetMapping("/search")
    public Result findBySearch(Params params) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (!isAdmin(currentUser)) {
            return Result.error("只有管理员可以查询用户管理列表");
        }
        PageInfo<User> info = userService.findBySearch(params);
        return Result.success(info);
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (!isAdmin(currentUser)) {
            return Result.error("只有管理员可以删除用户");
        }
        if (currentUser.getId().equals(id)) {
            return Result.error("不能删除当前登录账号");
        }
        userService.delete(id);
        return Result.success();
    }

    @PostMapping("/status")
    public Result updateStatus(@RequestBody User user) {
        User loginUser = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(loginUser)) {
            return Result.error("请先登录");
        }
        User currentUser = userService.findById(loginUser.getId());
        if (currentUser != null) {
            currentUser.setStatus(user.getStatus());
            userService.update(currentUser);
            return Result.success(currentUser);
        }
        return Result.error("用户不存在");
    }

    private boolean isAdmin(User user) {
        return user != null && "admin".equalsIgnoreCase(user.getRole());
    }

    private void removePrivateProfileFields(User user) {
        if (user == null) {
            return;
        }
        user.setPhone(null);
        user.setSoundNotify(null);
        user.setVibrateNotify(null);
        user.setDndMode(null);
        user.setDndStartTime(null);
        user.setDndEndTime(null);
    }
    
    /**
     * 获取系统统计数据
     */
    @GetMapping("/statistics")
    public Result getStatistics() {
        Map<String, Object> statistics = new HashMap<>();
        
        // 1. 用户总数
        statistics.put("totalUsers", userService.countAllUsers());
        
        // 2. 在线用户数（状态为ONLINE或BUSY的用户）
        statistics.put("onlineUsers", userService.countOnlineUsers());
        
        // 3. 总消息数（群聊 + 单聊）
        int groupMessages = imGroupService.countAllMessages();
        int singleMessages = imSingleService.countAllMessages();
        statistics.put("totalMessages", groupMessages + singleMessages);
        
        // 4. 今日消息数
        int todayGroupMessages = imGroupService.countTodayMessages();
        int todaySingleMessages = imSingleService.countTodayMessages();
        statistics.put("todayMessages", todayGroupMessages + todaySingleMessages);
        
        log.info("获取系统统计: {}", statistics);
        return Result.success(statistics);
    }
    
    /**
     * 更新通知设置
     */
    @PostMapping("/notifySettings")
    public Result updateNotifySettings(@RequestBody User user) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(currentUser)) {
            return Result.error("token验证失效，请重新登录");
        }
        
        User dbUser = userService.findById(currentUser.getId());
        if (dbUser != null) {
            // 更新通知设置
            dbUser.setSoundNotify(user.getSoundNotify());
            dbUser.setVibrateNotify(user.getVibrateNotify());
            dbUser.setDndMode(user.getDndMode());
            dbUser.setDndStartTime(user.getDndStartTime());
            dbUser.setDndEndTime(user.getDndEndTime());
            userService.update(dbUser);
            return Result.success(dbUser);
        }
        return Result.error("用户不存在");
    }
    
    /**
     * 获取通知设置
     */
    @GetMapping("/notifySettings")
    public Result getNotifySettings() {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(currentUser)) {
            return Result.error("token验证失效，请重新登录");
        }
        
        User dbUser = userService.findById(currentUser.getId());
        if (dbUser != null) {
            Map<String, Object> settings = new HashMap<>();
            settings.put("soundNotify", dbUser.getSoundNotify() != null ? dbUser.getSoundNotify() : 1);
            settings.put("vibrateNotify", dbUser.getVibrateNotify() != null ? dbUser.getVibrateNotify() : 1);
            settings.put("dndMode", dbUser.getDndMode() != null ? dbUser.getDndMode() : 0);
            settings.put("dndStartTime", dbUser.getDndStartTime());
            settings.put("dndEndTime", dbUser.getDndEndTime());
            return Result.success(settings);
        }
        return Result.error("用户不存在");
    }
}
