package com.example.controller;

import cn.hutool.core.lang.Dict;
import com.example.common.JwtTokenUtils;
import com.example.common.Result;
import com.example.entity.GroupSignTask;
import com.example.entity.User;
import com.example.service.GroupSignService;
import com.example.service.AuthorizationService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 群签到接口
 */
@RestController
@RequestMapping("/groupSign")
public class GroupSignController {

    @Resource
    private GroupSignService groupSignService;
    @Resource
    private AuthorizationService authorizationService;

    /**
     * 发起签到（老师/管理员）
     */
    @PostMapping("/create")
    public Result create(@RequestBody Dict data) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }

        Integer groupId = data.getInt("groupId");
        authorizationService.requireGroupManager(currentUser, groupId);
        String title = data.getStr("title");
        String endTime = data.getStr("endTime");
        Integer locationRequired = data.getInt("locationRequired");
        String locationName = data.getStr("locationName");
        Double latitude = data.getDouble("latitude");
        Double longitude = data.getDouble("longitude");
        Integer radiusMeter = data.getInt("radiusMeter");
        GroupSignTask task = groupSignService.createTask(groupId, title, endTime, currentUser,
                locationRequired, locationName, latitude, longitude, radiusMeter);
        return Result.success(task);
    }

    /**
     * 当前进行中的签到任务
     */
    @GetMapping("/current/{groupId}")
    public Result current(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        GroupSignTask current = groupSignService.findCurrentByGroupId(groupId);
        return Result.success(current);
    }

    /**
     * 历史签到任务列表
     */
    @GetMapping("/list/{groupId}")
    public Result list(@PathVariable Integer groupId) {
        authorizationService.requireGroupMember(JwtTokenUtils.getCurrentUser(), groupId);
        List<GroupSignTask> list = groupSignService.findByGroupId(groupId);
        return Result.success(list);
    }

    /**
     * 学生签到
     */
    @PostMapping("/checkin")
    public Result checkin(@RequestBody Dict data) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        Integer taskId = data.getInt("taskId");
        GroupSignTask task = groupSignService.findById(taskId);
        if (task == null) {
            return Result.error("签到任务不存在");
        }
        authorizationService.requireGroupMember(currentUser, task.getGroupId());
        Double latitude = data.getDouble("latitude");
        Double longitude = data.getDouble("longitude");
        groupSignService.checkIn(taskId, currentUser, latitude, longitude);
        return Result.success();
    }

    /**
     * 签到统计结果
     */
    @GetMapping("/result/{taskId}")
    public Result result(@PathVariable Integer taskId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        GroupSignTask task = groupSignService.findById(taskId);
        if (task == null) {
            return Result.error("签到任务不存在");
        }
        authorizationService.requireGroupMember(currentUser, task.getGroupId());
        Map<String, Object> result = groupSignService.getTaskResult(taskId, currentUser.getId());
        if (!authorizationService.canManageGroup(currentUser, task.getGroupId())) {
            result.remove("signedRecords");
            result.remove("unsignedUsers");
        }
        return Result.success(result);
    }

    /**
     * 提前结束签到
     */
    @PostMapping("/end/{taskId}")
    public Result end(@PathVariable Integer taskId) {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            return Result.error("请先登录");
        }
        GroupSignTask task = groupSignService.findById(taskId);
        if (task == null) {
            return Result.error("签到任务不存在");
        }
        authorizationService.requireGroupMember(currentUser, task.getGroupId());
        groupSignService.endTask(taskId, currentUser);
        return Result.success();
    }
}
