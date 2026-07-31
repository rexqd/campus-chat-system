package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.dao.GroupVoteDao;
import com.example.dao.VoteOptionDao;
import com.example.dao.VoteRecordDao;
import com.example.entity.GroupVote;
import com.example.entity.VoteOption;
import com.example.entity.VoteRecord;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class GroupVoteService {

    @Resource
    private GroupVoteDao groupVoteDao;
    
    @Resource
    private VoteOptionDao voteOptionDao;
    
    @Resource
    private VoteRecordDao voteRecordDao;

    /**
     * 创建投票
     */
    @Transactional
    public GroupVote createVote(GroupVote vote, List<String> options) {
        if (vote == null || vote.getGroupId() == null) {
            throw new CustomException("群聊ID不能为空");
        }
        if (vote.getTitle() == null || vote.getTitle().trim().isEmpty() || vote.getTitle().trim().length() > 200) {
            throw new CustomException("投票标题不能为空且不能超过200个字符");
        }
        if (vote.getVoteType() == null || (vote.getVoteType() != 0 && vote.getVoteType() != 1)) {
            throw new CustomException("投票类型无效");
        }
        if (options == null) {
            throw new CustomException("至少需要两个投票选项");
        }
        Set<String> normalizedOptions = new LinkedHashSet<>();
        for (String option : options) {
            if (option != null && !option.trim().isEmpty()) {
                if (option.trim().length() > 100) {
                    throw new CustomException("投票选项不能超过100个字符");
                }
                normalizedOptions.add(option.trim());
            }
        }
        if (normalizedOptions.size() < 2 || normalizedOptions.size() > 10) {
            throw new CustomException("投票选项数量需为2到10个且不能重复");
        }
        vote.setTitle(vote.getTitle().trim());
        options = new java.util.ArrayList<>(normalizedOptions);
        vote.setCreateTime(DateUtil.now());
        vote.setStatus(0);  // 进行中
        groupVoteDao.insertSelective(vote);
        
        // 保存投票选项
        for (int i = 0; i < options.size(); i++) {
            VoteOption option = new VoteOption();
            option.setVoteId(vote.getId());
            option.setOptionText(options.get(i));
            option.setOptionOrder(i);
            option.setVoteCount(0);
            voteOptionDao.insertSelective(option);
        }
        
        return vote;
    }

    /**
     * 查询群投票列表
     */
    public List<GroupVote> findByGroupId(Integer groupId) {
        return groupVoteDao.findByGroupId(groupId);
    }

    public GroupVote findById(Integer voteId) {
        return groupVoteDao.selectByPrimaryKey(voteId);
    }

    /**
     * 查询投票详情（包含选项和投票记录）
     */
    public Map<String, Object> getVoteDetail(Integer voteId, Integer userId) {
        Map<String, Object> result = new HashMap<>();
        
        // 查询投票信息
        GroupVote vote = groupVoteDao.selectByPrimaryKey(voteId);
        if (vote == null) {
            throw new CustomException("投票不存在");
        }
        
        // 查询选项
        List<VoteOption> options = voteOptionDao.findByVoteId(voteId);
        
        // 查询当前用户是否已投票
        VoteRecord userRecord = voteRecordDao.findByVoteIdAndUserId(voteId, userId);
        
        // 查询所有投票记录
        List<VoteRecord> records = voteRecordDao.findByVoteId(voteId);
        
        result.put("vote", vote);
        result.put("options", options);
        result.put("userVoted", userRecord != null);
        result.put("userChoice", userRecord != null ? userRecord.getOptionIds() : null);
        result.put("totalVotes", records.size());
        
        return result;
    }

    /**
     * 提交投票
     */
    @Transactional
    public void submitVote(Integer voteId, Integer userId, String userName, String optionIds) {
        // 检查投票是否存在
        GroupVote vote = groupVoteDao.selectByPrimaryKey(voteId);
        if (vote == null) {
            throw new CustomException("投票不存在");
        }
        if (optionIds == null || optionIds.trim().isEmpty()) {
            throw new CustomException("请选择投票选项");
        }
        
        // 检查是否已结束
        if (vote.getStatus() == 1) {
            throw new CustomException("投票已结束");
        }
        
        // 检查是否过期
        if (vote.getEndTime() != null && DateUtil.parse(vote.getEndTime()).getTime() < System.currentTimeMillis()) {
            throw new CustomException("投票已过期");
        }
        
        // 检查是否已投票
        VoteRecord existRecord = voteRecordDao.findByVoteIdAndUserId(voteId, userId);
        if (existRecord != null) {
            throw new CustomException("您已经投过票了");
        }
        
        String[] optionIdArray = optionIds.split(",");
        if (vote.getVoteType() != null && vote.getVoteType() == 0 && optionIdArray.length != 1) {
            throw new CustomException("单选投票只能选择一个选项");
        }
        Set<Integer> selectedIds = new LinkedHashSet<>();
        try {
            for (String optionId : optionIdArray) {
                selectedIds.add(Integer.valueOf(optionId.trim()));
            }
        } catch (NumberFormatException e) {
            throw new CustomException("投票选项无效");
        }
        if (selectedIds.isEmpty() || selectedIds.size() != optionIdArray.length) {
            throw new CustomException("投票选项不能重复");
        }
        for (Integer selectedId : selectedIds) {
            VoteOption selected = voteOptionDao.selectByPrimaryKey(selectedId);
            if (selected == null || !voteId.equals(selected.getVoteId())) {
                throw new CustomException("投票选项无效");
            }
        }

        // 保存投票记录
        VoteRecord record = new VoteRecord();
        record.setVoteId(voteId);
        record.setUserId(userId);
        record.setUserName(userName);
        record.setOptionIds(selectedIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
        record.setVoteTime(DateUtil.now());
        voteRecordDao.insertSelective(record);
        
        // 更新选项票数
        for (Integer selectedId : selectedIds) {
            voteOptionDao.incrementVoteCount(selectedId);
        }
    }

    /**
     * 结束投票
     */
    public void endVote(Integer voteId, Integer userId) {
        GroupVote vote = groupVoteDao.selectByPrimaryKey(voteId);
        if (vote == null) {
            throw new CustomException("投票不存在");
        }
        
        // 只有创建者可以结束投票
        if (!vote.getCreatorId().equals(userId)) {
            throw new CustomException("只有创建者可以结束投票");
        }
        
        vote.setStatus(1);
        groupVoteDao.updateByPrimaryKeySelective(vote);
    }

    /**
     * 删除投票
     */
    @Transactional
    public void deleteVote(Integer voteId, Integer userId) {
        GroupVote vote = groupVoteDao.selectByPrimaryKey(voteId);
        if (vote == null) {
            throw new CustomException("投票不存在");
        }
        
        // 只有创建者可以删除
        if (!vote.getCreatorId().equals(userId)) {
            throw new CustomException("只有创建者可以删除投票");
        }
        
        // 删除投票、选项、记录
        groupVoteDao.deleteByPrimaryKey(voteId);
        voteOptionDao.delete(new VoteOption() {{ setVoteId(voteId); }});
        voteRecordDao.delete(new VoteRecord() {{ setVoteId(voteId); }});
    }
}
