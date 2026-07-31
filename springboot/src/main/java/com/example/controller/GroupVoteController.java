package com.example.controller;

import cn.hutool.core.lang.Dict;
import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.GroupVote;
import com.example.entity.User;
import com.example.dto.GroupVoteCreateRequest;
import com.example.service.GroupVoteService;
import com.example.service.AuthorizationService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 群投票接口
 */
@RestController
@RequestMapping("/groupVote")
public class GroupVoteController {

    @Resource
    private GroupVoteService groupVoteService;
    @Resource
    private AuthorizationService authorizationService;

    /**
     * 创建投票
     */
    @PostMapping("/create")
    public Result create(@RequestBody GroupVoteCreateRequest data) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        authorizationService.requireGroupMember(currentUser, data.getGroupId());

        GroupVote vote = new GroupVote();
        vote.setGroupId(data.getGroupId());
        vote.setTitle(data.getTitle());
        vote.setDescription(data.getDescription());
        vote.setVoteType(data.getVoteType());
        vote.setEndTime(data.getEndTime());
        vote.setCreatorId(currentUser.getId());
        vote.setCreatorName(currentUser.getName());

        List<String> options = data.getOptions();
        
        GroupVote result = groupVoteService.createVote(vote, options);
        return Result.success(result);
    }

    /**
     * 查询群投票列表
     */
    @GetMapping("/list/{groupId}")
    public Result list(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        List<GroupVote> list = groupVoteService.findByGroupId(groupId);
        return Result.success(list);
    }

    /**
     * 查询投票详情
     */
    @GetMapping("/detail/{voteId}")
    public Result detail(@PathVariable Integer voteId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        GroupVote vote = groupVoteService.findById(voteId);
        if (vote == null) {
            return Result.error("投票不存在");
        }
        authorizationService.requireGroupMember(currentUser, vote.getGroupId());

        Map<String, Object> detail = groupVoteService.getVoteDetail(voteId, currentUser.getId());
        return Result.success(detail);
    }

    /**
     * 提交投票
     */
    @PostMapping("/submit")
    public Result submit(@RequestBody Dict data) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }

        Integer voteId = data.getInt("voteId");
        String optionIds = data.getStr("optionIds");  // 单选："1"  多选："1,2,3"

        GroupVote vote = groupVoteService.findById(voteId);
        if (vote == null) {
            return Result.error("投票不存在");
        }
        authorizationService.requireGroupMember(currentUser, vote.getGroupId());
        groupVoteService.submitVote(voteId, currentUser.getId(), currentUser.getName(), optionIds);
        return Result.success();
    }

    /**
     * 结束投票
     */
    @PostMapping("/end/{voteId}")
    public Result end(@PathVariable Integer voteId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        GroupVote vote = groupVoteService.findById(voteId);
        if (vote == null) {
            return Result.error("投票不存在");
        }
        authorizationService.requireGroupMember(currentUser, vote.getGroupId());

        groupVoteService.endVote(voteId, currentUser.getId());
        return Result.success();
    }

    /**
     * 删除投票
     */
    @DeleteMapping("/{voteId}")
    public Result delete(@PathVariable Integer voteId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        GroupVote vote = groupVoteService.findById(voteId);
        if (vote == null) {
            return Result.error("投票不存在");
        }
        authorizationService.requireGroupMember(currentUser, vote.getGroupId());

        groupVoteService.deleteVote(voteId, currentUser.getId());
        return Result.success();
    }
}
