package com.example.service;

import cn.hutool.core.lang.Dict;
import cn.hutool.core.date.DateUtil;
import com.example.dao.ImSingleDao;
import com.example.entity.ImSingle;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ImSingleService {

    @Resource
    private ImSingleDao imSingleDao;

    public ImSingle add(ImSingle imSingle) {
        imSingleDao.insertSelective(imSingle);
        return imSingle;
    }

    public ImSingle findById(Integer id) {
        return imSingleDao.selectByPrimaryKey(id);
    }
    public List<ImSingle> findByUsername(String fromUser, String toUser) {
        List<ImSingle> list = imSingleDao.findRecentByUsername(fromUser, toUser);
        imSingleDao.markConversationRead(fromUser, toUser);
        return list;
    }

    public List<ImSingle> findAllByUsername(String fromUser, String toUser) {
        return imSingleDao.findByUsername(fromUser, toUser);
    }

    public Dict findUnReadNums(String toUsername) {
        List<ImSingle> list = imSingleDao.findByToUsername(toUsername);
        Map<String, List<ImSingle>> collect = list.stream().collect(Collectors.groupingBy(ImSingle::getFromuser));
        Dict dict = Dict.create();
        collect.forEach((k,v) -> dict.set(k, v.size()));
        return dict;
    }

    /**
     * 撤回消息
     * @param id 消息ID
     */
    public void recallMessage(Integer id, String currentIdentity) {
        ImSingle imSingle = imSingleDao.selectByPrimaryKey(id);
        if (imSingle == null || !currentIdentity.equals(imSingle.getFromuser())) {
            throw new CustomException("只能撤回自己发送的消息");
        }
        if (imSingle.getTime() == null || System.currentTimeMillis() - DateUtil.parse(imSingle.getTime()).getTime() > 2 * 60 * 1000L) {
            throw new CustomException("消息发送超过2分钟，无法撤回");
        }
        imSingle.setRecalled(1);
        imSingleDao.updateByPrimaryKeySelective(imSingle);
    }
    
    /**
     * 查询所有单聊消息
     */
    public List<ImSingle> findAll() {
        return imSingleDao.selectAll();
    }

    public int countAllMessages() {
        return imSingleDao.countAllMessages();
    }

    public int countTodayMessages() {
        return imSingleDao.countTodayMessages();
    }

    /**
     * 搜索消息
     * @param fromUser 发送方
     * @param toUser 接收方
     * @param keyword 搜索关键词
     * @return 匹配的消息列表
     */
    public List<ImSingle> searchMessages(String fromUser, String toUser, String keyword) {
        return imSingleDao.searchMessages(fromUser, toUser, keyword);
    }

    /**
     * 转发消息
     * @param messageId 消息ID
     * @param targetUser 目标用户
     * @param forwardType 转发类型 (single/group)
     */
    public void forwardMessage(Integer messageId, String targetUser, String forwardType) {
        // 查找原始消息
        ImSingle originalMsg = imSingleDao.selectByPrimaryKey(messageId);
        if (originalMsg == null || originalMsg.getRecalled() == 1) {
            throw new RuntimeException("原消息不存在或已被撤回");
        }
        
        // 创建转发消息
        ImSingle forwardMsg = new ImSingle();
        forwardMsg.setContent(originalMsg.getContent());
        forwardMsg.setType(originalMsg.getType());
        forwardMsg.setForwarded(1);
        forwardMsg.setForwardFrom(originalMsg.getFromuser());
        forwardMsg.setForwardMsgId(messageId);
        
        // 注：这里的fromuser和touser需要在WebSocket中设置
        // 这里不直接保存，而是返回给前端通过WebSocket发送
    }
}
