package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.dao.ChatGroupDao;
import com.example.dao.GroupMemberDao;
import com.example.entity.ChatGroup;
import com.example.entity.GroupMember;
import com.example.entity.User;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

@Service
public class ChatGroupService {

    @Resource
    private ChatGroupDao chatGroupDao;
    
    @Resource
    private GroupMemberDao groupMemberDao;

    @Resource
    private UserService userService;

    /**
     * 创建群聊并添加成员
     */
    @Transactional
    public ChatGroup createGroup(ChatGroup chatGroup, List<Integer> memberIds) {
        // 设置创建时间
        chatGroup.setCreateTime(DateUtil.now());
        chatGroup.setUpdateTime(DateUtil.now());
        
        // 保存群聊
        chatGroupDao.insertSelective(chatGroup);
        
        // 添加创建者为成员
        GroupMember creatorMember = new GroupMember();
        creatorMember.setGroupId(chatGroup.getId());
        creatorMember.setUserId(chatGroup.getCreatorId());
        creatorMember.setUserName(chatGroup.getCreatorName());
        User creator = userService.findById(chatGroup.getCreatorId());
        creatorMember.setUserRole(creator == null ? "TEACHER" : creator.getRole());
        creatorMember.setIsAdmin(1);
        creatorMember.setJoinTime(DateUtil.now());
        groupMemberDao.insertSelective(creatorMember);
        
        // 添加其他成员
        if (memberIds != null && memberIds.size() > 0) {
            for (Integer memberId : memberIds) {
                if (memberId == null || memberId.equals(chatGroup.getCreatorId())
                        || groupMemberDao.findByGroupIdAndUserId(chatGroup.getId(), memberId) != null) {
                    continue;
                }
                User user = userService.findById(memberId);
                if (user == null || "AI".equalsIgnoreCase(user.getRole())) {
                    continue;
                }
                GroupMember member = new GroupMember();
                member.setGroupId(chatGroup.getId());
                member.setUserId(user.getId());
                member.setUserName(user.getName());
                member.setUserRole(user.getRole());
                member.setJoinTime(DateUtil.now());
                groupMemberDao.insertSelective(member);
            }
        }
        
        return chatGroup;
    }

    /**
     * 获取所有群聊
     */
    public List<ChatGroup> findAll() {
        return chatGroupDao.selectAll();
    }

    /**
     * 根据用户ID获取可见的群聊列表
     */
    public List<ChatGroup> findByUserId(Integer userId) {
        return chatGroupDao.findByUserId(userId);
    }

    /**
     * 根据ID获取群聊
     */
    public ChatGroup findById(Integer id) {
        return chatGroupDao.selectByPrimaryKey(id);
    }

    /**
     * 获取群成员列表
     */
    public List<GroupMember> getGroupMembers(Integer groupId) {
        return groupMemberDao.findByGroupId(groupId);
    }

    public GroupMember getGroupMember(Integer groupId, Integer userId) {
        if (groupId == null || userId == null) {
            return null;
        }
        return groupMemberDao.findByGroupIdAndUserId(groupId, userId);
    }

    public boolean isGroupMember(Integer groupId, Integer userId) {
        return Integer.valueOf(1).equals(groupId) || getGroupMember(groupId, userId) != null;
    }

    /**
     * 添加群成员
     */
    public void addMember(Integer groupId, Integer userId, String userName, String userRole) {
        if (chatGroupDao.selectByPrimaryKey(groupId) == null) {
            throw new CustomException("群聊不存在");
        }
        if (getGroupMember(groupId, userId) != null) {
            throw new CustomException("该用户已在群聊中");
        }
        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setUserName(userName);
        member.setUserRole(userRole);
        member.setJoinTime(DateUtil.now());
        groupMemberDao.insertSelective(member);
    }

    /**
     * 移除群成员
     */
    public void removeMember(Integer groupId, Integer userId) {
        groupMemberDao.deleteByGroupIdAndUserId(groupId, userId);
    }

    /**
     * 删除群聊
     */
    @Transactional
    public void deleteGroup(Integer groupId) {
        // 删除所有成员
        groupMemberDao.deleteByGroupId(groupId);
        // 删除群聊
        chatGroupDao.deleteByPrimaryKey(groupId);
    }

    /**
     * 更新群名称
     */
    public void updateGroupName(Integer groupId, String groupName) {
        ChatGroup chatGroup = chatGroupDao.selectByPrimaryKey(groupId);
        if (chatGroup != null) {
            chatGroup.setGroupName(groupName);
            chatGroup.setUpdateTime(DateUtil.now());
            chatGroupDao.updateByPrimaryKey(chatGroup);
        }
    }
}
