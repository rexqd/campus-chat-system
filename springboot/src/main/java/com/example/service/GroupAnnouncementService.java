package com.example.service;

import com.example.dao.GroupAnnouncementDao;
import com.example.entity.GroupAnnouncement;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class GroupAnnouncementService {

    @Resource
    private GroupAnnouncementDao groupAnnouncementDao;

    /**
     * 创建公告
     */
    public GroupAnnouncement create(GroupAnnouncement announcement) {
        groupAnnouncementDao.insertSelective(announcement);
        return announcement;
    }

    /**
     * 更新公告
     */
    public void update(GroupAnnouncement announcement) {
        groupAnnouncementDao.updateByPrimaryKeySelective(announcement);
    }

    /**
     * 删除公告
     */
    public void delete(Integer id) {
        groupAnnouncementDao.deleteByPrimaryKey(id);
    }

    /**
     * 根据ID查询
     */
    public GroupAnnouncement findById(Integer id) {
        return groupAnnouncementDao.selectByPrimaryKey(id);
    }

    /**
     * 根据群聊ID查询公告列表
     */
    public List<GroupAnnouncement> findByGroupId(Integer groupId) {
        return groupAnnouncementDao.findByGroupId(groupId);
    }

    /**
     * 获取群聊最新公告
     */
    public GroupAnnouncement findLatestByGroupId(Integer groupId) {
        return groupAnnouncementDao.findLatestByGroupId(groupId);
    }

    /**
     * 置顶/取消置顶
     */
    public void toggleTop(Integer id, Integer isTop) {
        GroupAnnouncement announcement = new GroupAnnouncement();
        announcement.setId(id);
        announcement.setIsTop(isTop);
        groupAnnouncementDao.updateByPrimaryKeySelective(announcement);
    }
}
