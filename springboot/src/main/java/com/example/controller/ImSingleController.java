package com.example.controller;

import cn.hutool.core.lang.Dict;
import com.example.common.Result;
import com.example.common.JwtTokenUtils;
import com.example.entity.ImSingle;
import com.example.entity.User;
import com.example.service.ImSingleService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
*  描述：单人聊天相关接口
*/
@RestController
@RequestMapping(value = "/imsingle")
public class ImSingleController {

    @Resource
    private ImSingleService imSingleService;

    /**
     * 查询所有消息
     */
    @GetMapping
    public Result findByFromUsername(@RequestParam String fromUser, @RequestParam String toUser) {
        String currentIdentity = currentIdentity();
        List<ImSingle> all = imSingleService.findByUsername(currentIdentity, toUser);
        return Result.success(all);
    }

    /**
     * 查询未读消息数量
     * @return 未读消息数量
     */
    @GetMapping("/unReadNums")
    public Result findUnReadNums(@RequestParam String toUsername) {
        Dict dict = imSingleService.findUnReadNums(currentIdentity());
        return Result.success(dict);
    }

    /**
     * 撤回消息
     * @param id 消息ID
     * @return 结果
     */
    @PostMapping("/recall/{id}")
    public Result recallMessage(@PathVariable Integer id) {
        imSingleService.recallMessage(id, currentIdentity());
        return Result.success();
    }

    /**
     * 搜索消息
     * @param fromUser 发送方
     * @param toUser 接收方
     * @param keyword 搜索关键词
     * @return 搜索结果
     */
    @GetMapping("/search")
    public Result searchMessages(@RequestParam String fromUser, @RequestParam String toUser, @RequestParam String keyword) {
        return Result.success(imSingleService.searchMessages(currentIdentity(), toUser, keyword));
    }

    /**
     * 转发消息
     * @param forwardData 转发数据
     * @return 结果
     */
    @PostMapping("/forward")
    public Result forwardMessage(@RequestBody Dict forwardData) {
        Integer messageId = forwardData.getInt("messageId");
        String targetUser = forwardData.getStr("targetUser");
        String forwardType = forwardData.getStr("forwardType"); // single 或 group
        
        imSingleService.forwardMessage(messageId, targetUser, forwardType);
        return Result.success();
    }

    private String currentIdentity() {
        User user = JwtTokenUtils.getCurrentUser();
        return (user.getRole() == null ? "USER" : user.getRole().toUpperCase()) + "_" + user.getName();
    }

}
