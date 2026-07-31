package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.GroupAnnouncement;
import com.example.entity.User;
import com.example.service.GroupAnnouncementService;
import com.example.service.AuthorizationService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 群公告接口
 */
@RestController
@RequestMapping("/groupAnnouncement")
public class GroupAnnouncementController {

    @Resource
    private GroupAnnouncementService groupAnnouncementService;
    @Resource
    private AuthorizationService authorizationService;

    /**
     * 创建公告
     */
    @PostMapping("/create")
    public Result create(@RequestBody GroupAnnouncement announcement) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        authorizationService.requireGroupManager(currentUser, announcement.getGroupId());
        
        announcement.setCreatorId(currentUser.getId());
        announcement.setCreatorName(currentUser.getName());
        
        GroupAnnouncement created = groupAnnouncementService.create(announcement);
        return Result.success(created);
    }

    /**
     * 更新公告
     */
    @PutMapping("/update")
    public Result update(@RequestBody GroupAnnouncement announcement) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        // 检查权限：只有创建者可以编辑
        GroupAnnouncement existing = groupAnnouncementService.findById(announcement.getId());
        if (existing == null) {
            return Result.error("公告不存在");
        }
        authorizationService.requireGroupManager(currentUser, existing.getGroupId());
        announcement.setGroupId(existing.getGroupId());
        announcement.setCreatorId(existing.getCreatorId());
        announcement.setCreatorName(existing.getCreatorName());
        
        groupAnnouncementService.update(announcement);
        return Result.success();
    }

    /**
     * 删除公告
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        // 检查权限：只有创建者可以删除
        GroupAnnouncement existing = groupAnnouncementService.findById(id);
        if (existing == null) {
            return Result.error("公告不存在");
        }
        
        authorizationService.requireGroupManager(currentUser, existing.getGroupId());
        
        groupAnnouncementService.delete(id);
        return Result.success();
    }

    /**
     * 查询群聊公告列表
     */
    @GetMapping("/list/{groupId}")
    public Result list(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        List<GroupAnnouncement> list = groupAnnouncementService.findByGroupId(groupId);
        return Result.success(list);
    }

    /**
     * 获取最新公告
     */
    @GetMapping("/latest/{groupId}")
    public Result latest(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        GroupAnnouncement announcement = groupAnnouncementService.findLatestByGroupId(groupId);
        return Result.success(announcement);
    }

    /**
     * 置顶/取消置顶
     */
    @PutMapping("/toggleTop/{id}")
    public Result toggleTop(@PathVariable Integer id, @RequestParam Integer isTop) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        // 检查权限：只有创建者可以操作
        GroupAnnouncement existing = groupAnnouncementService.findById(id);
        if (existing == null) {
            return Result.error("公告不存在");
        }
        
        authorizationService.requireGroupManager(currentUser, existing.getGroupId());
        
        groupAnnouncementService.toggleTop(id, isTop);
        return Result.success();
    }
}
