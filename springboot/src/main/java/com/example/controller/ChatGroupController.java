package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.ChatGroup;
import com.example.entity.GroupMember;
import com.example.entity.User;
import com.example.dto.ChatGroupCreateRequest;
import com.example.service.ChatGroupService;
import com.example.service.AuthorizationService;
import com.example.service.UserService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chatGroup")
public class ChatGroupController {

    @Resource
    private ChatGroupService chatGroupService;
    @Resource
    private AuthorizationService authorizationService;
    @Resource
    private UserService userService;

    /**
     * 创建群聊
     */
    @PostMapping("/create")
    public Result create(@RequestBody ChatGroupCreateRequest params) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        // 权限检查：只有admin和teacher可以创建群聊
        if (!authorizationService.isTeacherOrAdmin(currentUser)) {
            return Result.error("只有管理员和老师可以创建群聊");
        }
        
        // 构建群聊对象
        ChatGroup chatGroup = new ChatGroup();
        if (params.getGroupName() == null || params.getGroupName().trim().length() < 2
                || params.getGroupName().trim().length() > 30) {
            return Result.error("群聊名称长度需为2到30个字符");
        }
        chatGroup.setGroupName(params.getGroupName().trim());
        chatGroup.setGroupAvatar(params.getGroupAvatar());
        chatGroup.setDescription(params.getDescription());
        chatGroup.setCreatorId(currentUser.getId());
        chatGroup.setCreatorName(currentUser.getName());
        
        // 获取成员信息
        List<Integer> memberIds = params.getMemberIds();
        // 创建群聊
        ChatGroup created = chatGroupService.createGroup(chatGroup, memberIds);
        return Result.success(created);
    }

    /**
     * 获取用户可见的群聊列表
     */
    @GetMapping("/list")
    public Result list() {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        List<ChatGroup> groups = chatGroupService.findByUserId(currentUser.getId());
        return Result.success(groups);
    }

    /**
     * 获取群成员列表
     */
    @GetMapping("/members/{groupId}")
    public Result getMembers(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        List<GroupMember> members = chatGroupService.getGroupMembers(groupId);
        return Result.success(members);
    }

    /**
     * 添加群成员
     */
    @PostMapping("/addMember")
    public Result addMember(@RequestBody Map<String, Object> params) {
        Integer groupId = (Integer) params.get("groupId");
        Integer userId = (Integer) params.get("userId");
        authorizationService.requireGroupManager(JwtTokenUtils.getCurrentUser(), groupId);
        User target = userService.findById(userId);
        if (target == null) {
            return Result.error("用户不存在");
        }
        chatGroupService.addMember(groupId, userId, target.getName(), target.getRole());
        return Result.success();
    }

    /**
     * 移除群成员
     */
    @DeleteMapping("/removeMember/{groupId}/{userId}")
    public Result removeMember(@PathVariable Integer groupId, @PathVariable Integer userId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        ChatGroup group = chatGroupService.findById(groupId);
        if (group == null) {
            return Result.error("群聊不存在");
        }
        if (group.getCreatorId() != null && group.getCreatorId().equals(userId)) {
            return Result.error("群创建者不能退出或被移除，请先转移群所有权");
        }
        if (!currentUser.getId().equals(userId)) {
            authorizationService.requireGroupManager(currentUser, groupId);
        } else {
            authorizationService.requireGroupMember(currentUser, groupId);
        }
        chatGroupService.removeMember(groupId, userId);
        return Result.success();
    }

    /**
     * 删除群聊
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        ChatGroup group = chatGroupService.findById(id);
        if (group == null) {
            return Result.error("群聊不存在");
        }
        
        authorizationService.requireGroupManager(currentUser, id);
        
        chatGroupService.deleteGroup(id);
        return Result.success();
    }

    /**
     * 更新群名称
     */
    @PutMapping("/updateName/{groupId}")
    public Result updateGroupName(@PathVariable Integer groupId, @RequestParam String groupName) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        ChatGroup group = chatGroupService.findById(groupId);
        if (group == null) {
            return Result.error("群聊不存在");
        }
        
        // 权限检查：创建者或admin可以修改群名称
        authorizationService.requireGroupManager(currentUser, groupId);
        
        // 验证群名称
        if (groupName == null || groupName.trim().isEmpty()) {
            return Result.error("群名称不能为空");
        }
        
        chatGroupService.updateGroupName(groupId, groupName.trim());
        return Result.success();
    }
}
