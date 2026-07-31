package com.example.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.example.common.JwtTokenUtils;
import com.example.dao.GroupMemberDao;
import com.example.dao.ImGroupDao;
import com.example.entity.ChatGroup;
import com.example.entity.GroupMember;
import com.example.entity.ImGroup;
import com.example.entity.User;
import com.example.exception.CustomException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class ImGroupService {

    @Resource
    private ImGroupDao imGroupDao;
    
    @Resource
    private GroupMemberDao groupMemberDao;
    
    @Resource
    private ChatGroupService chatGroupService;

    public ImGroup add(ImGroup imGroup) {
        imGroupDao.insertSelective(imGroup);
        return imGroup;
    }

    public void delete(Integer id) {
        imGroupDao.deleteByPrimaryKey(id);
    }

    public void update(ImGroup imGroup) {
        imGroupDao.updateByPrimaryKeySelective(imGroup);
    }

    public ImGroup findById(Integer id) {
        return imGroupDao.selectByPrimaryKey(id);
    }

    public List<ImGroup> findAll() {
        return imGroupDao.findBySearch(null);
    }

    public PageInfo<ImGroup> findPage(ImGroup search, Integer pageNum, Integer pageSize) {
        User user = JwtTokenUtils.getCurrentUser();
        if (ObjectUtil.isNull(user)) {
            throw new CustomException("token验证失效");
        }
        PageHelper.startPage(pageNum, pageSize);
        List<ImGroup> all = findByCondition(user, search);

        return PageInfo.of(all);
    }

    public List<ImGroup> findByCondition(User user, ImGroup search) {
		return imGroupDao.findBySearch(search);
    }

    public void recallMessage(Integer id, User currentUser) {
        ImGroup imGroup = imGroupDao.selectByPrimaryKey(id);
        if (imGroup == null || currentUser == null || !currentUser.getName().equals(imGroup.getName())) {
            throw new CustomException("只能撤回自己发送的消息");
        }
        if (imGroup.getTime() == null || System.currentTimeMillis() - DateUtil.parse(imGroup.getTime()).getTime() > 2 * 60 * 1000L) {
            throw new CustomException("消息发送超过2分钟，无法撤回");
        }
        imGroup.setRecalled(1);
        imGroupDao.updateByPrimaryKeySelective(imGroup);
    }

    public List<ImGroup> findByGroupId(Integer groupId) {
        return imGroupDao.findRecentByGroupId(groupId);
    }

    public List<ImGroup> findAllByGroupId(Integer groupId) {
        ImGroup search = new ImGroup();
        search.setGroupId(groupId);
        return imGroupDao.findBySearch(search);
    }

    public int countAllMessages() {
        return imGroupDao.countAllMessages();
    }

    public int countTodayMessages() {
        return imGroupDao.countTodayMessages();
    }

    /**
     * 搜索消息
     * @param groupId 群聊ID
     * @param keyword 搜索关键词
     * @return 匹配的消息列表
     */
    public List<ImGroup> searchMessages(Integer groupId, String keyword) {
        return imGroupDao.searchMessages(groupId, keyword);
    }

    /**
     * 转发消息到群聊
     * @param messageId 消息ID
     * @param targetGroupId 目标群组ID
     * @param sourceType 来源类型 (single/group)
     */
    public void forwardMessage(Integer messageId, Integer targetGroupId, String sourceType) {
        // 根据来源类型查找原始消息
        // 实际会在前端通过WebSocket处理，这里仅作为预留接口
    }

    /**
     * 设置/取消管理员
     * @param groupId 群聊ID
     * @param userId 用户ID
     * @param isAdmin 0-取消管理员 1-设置为管理员
     * @param operatorId 操作人ID
     */
    public void setAdmin(Integer groupId, Integer userId, Integer isAdmin, Integer operatorId) {
        // 检查权限：只有群主和admin可以设置管理员
        ChatGroup group = chatGroupService.findById(groupId);
        if (group == null) {
            throw new CustomException("群聊不存在");
        }
        
        User operator = JwtTokenUtils.getCurrentUser();
        if (!group.getCreatorId().equals(operatorId) && !"admin".equalsIgnoreCase(operator.getRole())) {
            throw new CustomException("只有群主和系统管理员可以设置管理员");
        }
        
        // 不能对群主操作
        if (group.getCreatorId().equals(userId)) {
            throw new CustomException("不能对群主进行此操作");
        }
        
        groupMemberDao.setAdmin(groupId, userId, isAdmin);
    }

    /**
     * 禁言/解禁成员
     * @param groupId 群聊ID
     * @param userId 用户ID
     * @param isMuted 0-解除禁言 1-禁言
     * @param operatorName 操作人名称
     */
    public void setMute(Integer groupId, Integer userId, Integer isMuted, String operatorName) {
        // 检查目标用户是否是群主
        ChatGroup group = chatGroupService.findById(groupId);
        if (group == null) {
            throw new CustomException("群聊不存在");
        }
        
        if (group.getCreatorId().equals(userId)) {
            throw new CustomException("不能对群主进行此操作");
        }
        
        String mutedTime = isMuted == 1 ? DateUtil.now() : null;
        String mutedBy = isMuted == 1 ? operatorName : null;
        
        groupMemberDao.setMute(groupId, userId, isMuted, mutedBy, mutedTime);
    }
}
