package com.example.controller;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.Result;
import com.example.common.JwtTokenUtils;
import com.example.entity.User;
import com.example.entity.Notice;
import com.example.entity.Params;
import com.example.service.NoticeService;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/notice")
public class NoticeController {

    @Resource
    private NoticeService noticeService;

    @PostMapping
    public Result update(@RequestBody Notice notice) {
        if (!isAdmin()) {
            return Result.error("只有管理员可以维护系统公告");
        }
        if (ObjectUtil.isEmpty(notice.getId())) {
            noticeService.add(notice);
        } else {
            noticeService.update(notice);
        }
        return Result.success();
    }

    @GetMapping
    public Result findTop() {
        List<Notice> list = noticeService.findTop();
        return Result.success(list);
    }

    @GetMapping("/search")
    public Result findBySearch(Params params) {
        if (!isAdmin()) {
            return Result.error("只有管理员可以查询公告管理列表");
        }
        PageInfo<Notice> info = noticeService.findBySearch(params);
        return Result.success(info);
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        if (!isAdmin()) {
            return Result.error("只有管理员可以删除系统公告");
        }
        noticeService.delete(id);
        return Result.success();
    }

    private boolean isAdmin() {
        User user = JwtTokenUtils.getCurrentUser();
        return user != null && "admin".equalsIgnoreCase(user.getRole());
    }

}
