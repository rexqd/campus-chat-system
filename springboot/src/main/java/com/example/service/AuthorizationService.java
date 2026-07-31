package com.example.service;

import com.example.entity.ChatGroup;
import com.example.entity.GroupMember;
import com.example.entity.User;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/** 统一处理角色和群资源权限，避免只在前端隐藏按钮。 */
@Service
public class AuthorizationService {
    @Resource
    private ChatGroupService chatGroupService;

    public boolean isAdmin(User user) {
        return user != null && "admin".equalsIgnoreCase(user.getRole());
    }

    public boolean isTeacherOrAdmin(User user) {
        return user != null && (isAdmin(user) || "teacher".equalsIgnoreCase(user.getRole()));
    }

    public boolean isGroupMember(User user, Integer groupId) {
        return user != null && chatGroupService.isGroupMember(groupId, user.getId());
    }

    public boolean canManageGroup(User user, Integer groupId) {
        if (user == null || groupId == null) {
            return false;
        }
        if (isAdmin(user)) {
            return true;
        }
        ChatGroup group = chatGroupService.findById(groupId);
        if (group != null && user.getId().equals(group.getCreatorId())) {
            return true;
        }
        GroupMember member = chatGroupService.getGroupMember(groupId, user.getId());
        return member != null && Integer.valueOf(1).equals(member.getIsAdmin());
    }

    public void requireGroupMember(User user, Integer groupId) {
        if (!isGroupMember(user, groupId)) {
            throw new CustomException("无权访问该群聊");
        }
    }

    public void requireGroupManager(User user, Integer groupId) {
        if (!canManageGroup(user, groupId)) {
            throw new CustomException("只有群主、群管理员或系统管理员可以执行此操作");
        }
    }
}
