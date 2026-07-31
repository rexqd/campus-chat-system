package com.example.controller;

import cn.hutool.core.lang.Dict;
import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.common.MessageSanitizer;
import com.example.entity.ImGroup;
import com.example.entity.User;
import com.example.service.ImGroupService;
import com.example.service.AuthorizationService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
*  描述：群组聊天相关接口
*/
@RestController
@RequestMapping(value = "/imGroup")
public class ImGroupController {

    @Resource
    private ImGroupService imGroupService;

    @Resource
    private AuthorizationService authorizationService;

    /**
     * 描述：新增
     */
    @PostMapping
    public Result add(@RequestBody ImGroup imGroup) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        authorizationService.requireGroupMember(currentUser, imGroup.getGroupId());
        imGroup.setName(currentUser.getName());
        imGroup.setAvatar(currentUser.getAvatar());
        imGroup.setId(null);
        imGroup.setContent(MessageSanitizer.plainText(imGroup.getContent()));
        imGroup.setReplyContent(MessageSanitizer.plainText(imGroup.getReplyContent()));
        imGroup.setType(MessageSanitizer.safeMessageType(imGroup.getType()));
        imGroup.setTime(cn.hutool.core.date.DateUtil.now());
        imGroup.setRecalled(0);
        imGroupService.add(imGroup);
        return Result.success(imGroup);
    }

    /**
     * 描述：根据ID删除
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        ImGroup message = imGroupService.findById(id);
        if (message == null) {
            return Result.error("消息不存在");
        }
        authorizationService.requireGroupManager(JwtTokenUtils.getCurrentUser(), message.getGroupId());
        imGroupService.delete(id);
        return Result.success();
    }

    /**
     * 描述：更新
     */
    @PutMapping
    public Result update(@RequestBody ImGroup imGroup) {
        ImGroup existing = imGroupService.findById(imGroup.getId());
        if (existing == null) {
            return Result.error("消息不存在");
        }
        authorizationService.requireGroupManager(JwtTokenUtils.getCurrentUser(), existing.getGroupId());
        existing.setContent(MessageSanitizer.plainText(imGroup.getContent()));
        existing.setReplyContent(MessageSanitizer.plainText(imGroup.getReplyContent()));
        imGroupService.update(existing);
        return Result.success();
    }

    /**
     * 描述：根据ID查询
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Integer id) {
        ImGroup imGroup = imGroupService.findById(id);
        if (imGroup != null) {
            authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), imGroup.getGroupId());
        }
        return Result.success(imGroup);
    }

    /**
     * 描述：查询所有
     */
    @GetMapping
    public Result all(@RequestParam(required = false) Integer groupId) {
        if (groupId != null) {
            authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
            return Result.success(imGroupService.findByGroupId(groupId));
        }
        if (!authorizationService.isAdmin(JwtTokenUtils.getCurrentUser())) {
            return Result.error("必须指定群聊ID");
        }
        return Result.success(imGroupService.findAll());
    }

    /**
     * 描述：分页查询
     */
    @PostMapping("/page")
    public Result page(@RequestBody ImGroup search,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "5") Integer pageSize) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), search.getGroupId());
        return Result.success(imGroupService.findPage(search, pageNum, pageSize));
    }

    /**
     * 撤回消息
     * @param id 消息ID
     * @return 结果
     */
    @PostMapping("/recall/{id}")
    public Result recallMessage(@PathVariable Integer id) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        ImGroup message = imGroupService.findById(id);
        if (message == null) {
            return Result.error("消息不存在");
        }
        authorizationService.requireGroupMember(currentUser, message.getGroupId());
        imGroupService.recallMessage(id, currentUser);
        return Result.success();
    }

    /**
     * 搜索消息
     * @param groupId 群聊ID
     * @param keyword 搜索关键词
     * @return 搜索结果
     */
    @GetMapping("/search")
    public Result searchMessages(@RequestParam Integer groupId, @RequestParam String keyword) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        return Result.success(imGroupService.searchMessages(groupId, keyword));
    }

    /**
     * 转发消息到群聊
     * @param forwardData 转发数据
     * @return 结果
     */
    @PostMapping("/forward")
    public Result forwardMessage(@RequestBody Dict forwardData) {
        Integer messageId = forwardData.getInt("messageId");
        Integer targetGroupId = forwardData.getInt("targetGroupId");
        String sourceType = forwardData.getStr("sourceType"); // single 或 group
        
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), targetGroupId);
        imGroupService.forwardMessage(messageId, targetGroupId, sourceType);
        return Result.success();
    }

    /**
     * 设置/取消管理员
     * @param data 数据：{groupId, userId, isAdmin}
     * @return 结果
     */
    @PostMapping("/setAdmin")
    public Result setAdmin(@RequestBody Dict data) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        Integer groupId = data.getInt("groupId");
        Integer userId = data.getInt("userId");
        Integer isAdmin = data.getInt("isAdmin");
        authorizationService.requireGroupManager(currentUser, groupId);
        imGroupService.setAdmin(groupId, userId, isAdmin, currentUser.getId());
        return Result.success();
    }

    /**
     * 禁言/解禁成员
     * @param data 数据：{groupId, userId, isMuted}
     * @return 结果
     */
    @PostMapping("/setMute")
    public Result setMute(@RequestBody Dict data) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        
        Integer groupId = data.getInt("groupId");
        Integer userId = data.getInt("userId");
        Integer isMuted = data.getInt("isMuted");
        
        authorizationService.requireGroupManager(currentUser, groupId);
        imGroupService.setMute(groupId, userId, isMuted, currentUser.getName());
        return Result.success();
    }

}
