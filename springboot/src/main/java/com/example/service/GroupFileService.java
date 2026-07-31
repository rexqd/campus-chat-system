package com.example.service;

import com.example.dao.GroupFileDao;
import com.example.entity.GroupFile;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class GroupFileService {

    @Resource
    private GroupFileDao groupFileDao;

    /**
     * 上传文件
     */
    public GroupFile upload(GroupFile groupFile) {
        groupFileDao.insertSelective(groupFile);
        return groupFile;
    }

    /**
     * 删除文件
     */
    public void delete(Integer id) {
        groupFileDao.deleteByPrimaryKey(id);
    }

    /**
     * 根据ID查询
     */
    public GroupFile findById(Integer id) {
        return groupFileDao.selectByPrimaryKey(id);
    }

    /**
     * 根据群聊ID查询文件列表
     */
    public List<GroupFile> findByGroupId(Integer groupId) {
        return groupFileDao.findByGroupId(groupId);
    }

    /**
     * 增加下载次数
     */
    public void incrementDownloadCount(Integer id) {
        groupFileDao.incrementDownloadCount(id);
    }
}
