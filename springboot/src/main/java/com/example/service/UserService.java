package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.JwtTokenUtils;
import com.example.dao.UserDao;
import com.example.entity.User;
import com.example.entity.Params;
import com.example.exception.CustomException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

@Service
public class UserService {

    @Resource
    private UserDao userDao;
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int PBKDF2_ITERATIONS = 210000;
    private static final int PBKDF2_KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;
    private static final int MIN_PASSWORD_LENGTH = 8;

    public List<User> findAll() {
        return userDao.selectAll();
    }

    public int countAllUsers() {
        return userDao.countAllUsers();
    }

    public int countOnlineUsers() {
        return userDao.countOnlineUsers();
    }

    public PageInfo<User> findBySearch(Params params) {
        // 开启分页查询
        PageHelper.startPage(params.getPageNum(), params.getPageSize());
        // 接下来的查询会自动按照当前开启的分页设置来查询
        List<User> list = userDao.findBySearch(params);
        return PageInfo.of(list);
    }

    public void add(User admin) {
        // 1. 用户名一定要有，否则不让新增（后面需要用户名登录）
        if (admin.getName() == null || admin.getName().trim().isEmpty()) {
            throw new CustomException("用户名不能为空");
        }
        admin.setName(admin.getName().trim());
        if (admin.getName().length() > 50) {
            throw new CustomException("用户名不能超过50个字符");
        }
        // 2. 进行重复性判断，同一名字的管理员不允许重复新增：只要根据用户名去数据库查询一下就可以了
        User user = userDao.findByName(admin.getName());
        if (user != null) {
            // 说明已经有了，这里我们就要提示前台不允许新增了
            throw new CustomException("该用户名已存在，请更换用户名");
        }
        validateNewPassword(admin.getPassword());
        // 密码统一哈希存储，避免明文入库
        if (!isHashedPassword(admin.getPassword())) {
            admin.setPassword(hashPassword(admin.getPassword()));
        }
        if (ObjectUtil.isEmpty(admin.getAvatar())) {
            // Avoid hardcoded external/old ports; frontend will provide a local default avatar if empty.
            admin.setAvatar("");
        }
        userDao.insertSelective(admin);
    }

    public void update(User user) {
        // 兼容后台管理场景：如果传入的是明文密码则自动哈希
        if (ObjectUtil.isNotEmpty(user.getPassword()) && !isHashedPassword(user.getPassword())) {
            validateNewPassword(user.getPassword());
            user.setPassword(hashPassword(user.getPassword()));
        }
        userDao.updateByPrimaryKeySelective(user);
    }

    public User updateProfile(Integer userId, User input) {
        User dbUser = userDao.selectByPrimaryKey(userId);
        if (dbUser == null) {
            throw new CustomException("用户不存在");
        }
        dbUser.setSex(input.getSex());
        dbUser.setAge(input.getAge());
        dbUser.setPhone(input.getPhone());
        dbUser.setAvatar(input.getAvatar());
        if (ObjectUtil.isNotEmpty(input.getStatus())) {
            dbUser.setStatus(input.getStatus());
        }
        userDao.updateByPrimaryKeySelective(dbUser);
        return dbUser;
    }

    public void delete(Integer id) {
        userDao.deleteByPrimaryKey(id);
    }

    public User login(User admin) {
        // 1. 进行一些非空判断
        if (admin.getName() == null || "".equals(admin.getName())) {
            throw new CustomException("用户名不能为空");
        }
        if (admin.getPassword() == null || "".equals(admin.getPassword())) {
            throw new CustomException("密码不能为空");
        }
        // 2. 先按用户名查询，再进行密码比对（支持旧明文账号平滑迁移）
        User user = userDao.findByName(admin.getName());
        if (user == null) {
            // 如果查出来没有，那说明输入的用户名或者密码有误，提示用户，不允许登录
            throw new CustomException("用户名或密码输入错误");
        }
        if ("AI".equalsIgnoreCase(user.getRole())) {
            throw new CustomException("该账号不允许交互式登录");
        }
        boolean loginOk = verifyPassword(admin.getPassword(), user.getPassword());
        if (!loginOk) {
            throw new CustomException("用户名或密码输入错误");
        }

        // 老账号兼容迁移：若数据库仍是明文，登录成功后自动升级为哈希
        if (!isHashedPassword(user.getPassword())) {
            user.setPassword(hashPassword(admin.getPassword()));
            userDao.updateByPrimaryKeySelective(user);
        }

        // 如果查出来了有，那说明确实有这个管理员，而且输入的用户名和密码都对；
        // 生成该登录用户对应的token，然后跟着user一起返回到前台
        String token = JwtTokenUtils.genToken(user.getId().toString(), user.getPassword());
        user.setToken(token);
        // 避免向前端返回密码字段
        user.setPassword(null);
        return user;
    }

    public void updatePassword(Integer userId, String oldPassword, String newPassword) {
        if (ObjectUtil.isEmpty(oldPassword)) {
            throw new CustomException("原密码不能为空");
        }
        if (ObjectUtil.isEmpty(newPassword)) {
            throw new CustomException("新密码不能为空");
        }
        validateNewPassword(newPassword);
        if (oldPassword.equals(newPassword)) {
            throw new CustomException("新密码不能与原密码相同");
        }
        User dbUser = userDao.selectByPrimaryKey(userId);
        if (dbUser == null) {
            throw new CustomException("用户不存在");
        }
        if (!verifyPassword(oldPassword, dbUser.getPassword())) {
            throw new CustomException("原密码输入错误");
        }
        dbUser.setPassword(hashPassword(newPassword));
        userDao.updateByPrimaryKeySelective(dbUser);
    }

    public User findById(Integer id) {
        return userDao.selectByPrimaryKey(id);
    }

    public User findByName(String name) {
        return userDao.findByName(name);
    }

    private boolean verifyPassword(String inputPassword, String dbPassword) {
        if (ObjectUtil.isEmpty(dbPassword)) {
            return false;
        }
        if (dbPassword.startsWith("pbkdf2$")) {
            return verifyPbkdf2Password(inputPassword, dbPassword);
        }
        // 如果数据库中已有BCrypt格式密码，但当前环境无BCrypt依赖，先直接判失败
        //（该项目历史数据通常为明文，不受影响）
        if (dbPassword.startsWith("$2a$") || dbPassword.startsWith("$2b$") || dbPassword.startsWith("$2y$")) {
            return false;
        }
        // 兼容历史明文密码
        return inputPassword.equals(dbPassword);
    }

    private void validateNewPassword(String password) {
        if (ObjectUtil.isEmpty(password)) {
            throw new CustomException("密码不能为空");
        }
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > 72) {
            throw new CustomException("密码长度需为8到72个字符");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new CustomException("密码必须同时包含字母和数字");
        }
    }

    private boolean isHashedPassword(String password) {
        return ObjectUtil.isNotEmpty(password)
                && (password.startsWith("pbkdf2$")
                || password.startsWith("$2a$")
                || password.startsWith("$2b$")
                || password.startsWith("$2y$"));
    }

    private String hashPassword(String rawPassword) {
        try {
            byte[] salt = new byte[SALT_LENGTH];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_LENGTH);
            byte[] hash = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).getEncoded();
            return "pbkdf2$" + PBKDF2_ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new CustomException("密码加密失败");
        }
    }

    private boolean verifyPbkdf2Password(String rawPassword, String encodedPassword) {
        try {
            String[] parts = encodedPassword.split("\\$");
            if (parts.length != 4) {
                return false;
            }
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[3]);

            PBEKeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, iterations, expectedHash.length * 8);
            byte[] actualHash = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(actualHash, expectedHash);
        } catch (Exception e) {
            return false;
        }
    }
}
