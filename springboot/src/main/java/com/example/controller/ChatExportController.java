package com.example.controller;

import com.example.common.JwtTokenUtils;
import com.example.entity.GroupMember;
import com.example.entity.ImGroup;
import com.example.entity.ImSingle;
import com.example.entity.User;
import com.example.entity.ChatGroup;
import com.example.service.ChatGroupService;
import com.example.service.ImGroupService;
import com.example.service.ImSingleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 聊天记录导出（TXT）
 */
@RestController
@RequestMapping("/export/chat")
public class ChatExportController {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private ImSingleService imSingleService;

    @Resource
    private ImGroupService imGroupService;

    @Resource
    private ChatGroupService chatGroupService;

    @GetMapping("/single")
    public void exportSingleChat(@RequestParam String toUser,
                                 @RequestParam(required = false) String startTime,
                                 @RequestParam(required = false) String endTime,
                                 HttpServletResponse response) throws IOException {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
            return;
        }

        String fromUser = currentUser.getRole() + "_" + currentUser.getName();
        List<ImSingle> messages = imSingleService.findAllByUsername(fromUser, toUser).stream()
                .filter(msg -> inTimeRange(msg.getTime(), startTime, endTime))
                .sorted(Comparator.comparing(ImSingle::getId))
                .collect(Collectors.toList());

        String targetName = toUser.contains("_") ? toUser.substring(toUser.indexOf('_') + 1) : toUser;
        String title = "单聊记录导出";
        String fileName = "single-" + sanitizeFileName(currentUser.getName()) + "-" + sanitizeFileName(targetName) + ".txt";
        String content = buildSingleTextContent(title, fromUser, toUser, messages, startTime, endTime);
        writeTextFile(response, fileName, content);
    }

    @GetMapping("/group")
    public void exportGroupChat(@RequestParam Integer groupId,
                                @RequestParam(required = false) String startTime,
                                @RequestParam(required = false) String endTime,
                                @RequestParam(defaultValue = "true") Boolean includeSystem,
                                HttpServletResponse response) throws IOException {
        User currentUser = JwtTokenUtils.getCurrentUser();
        if (currentUser == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
            return;
        }

        boolean isMember;
        if (groupId == 1) {
            // 默认聊天室允许已登录用户导出
            isMember = true;
        } else {
            isMember = chatGroupService.getGroupMembers(groupId).stream()
                    .map(GroupMember::getUserId)
                    .anyMatch(id -> id != null && id.equals(currentUser.getId()));
        }
        if (!isMember) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "无权导出该群聊记录");
            return;
        }

        List<ImGroup> messages = imGroupService.findAllByGroupId(groupId).stream()
                .filter(msg -> inTimeRange(msg.getTime(), startTime, endTime))
                .filter(msg -> includeSystem || !isSystemMessage(msg))
                .sorted(Comparator.comparing(ImGroup::getId))
                .collect(Collectors.toList());

        String groupName = "group-" + groupId;
        ChatGroup group = chatGroupService.findById(groupId);
        if (group != null && group.getGroupName() != null) {
            groupName = group.getGroupName();
        }
        String title = "群聊记录导出";
        String fileName = "group-" + groupId + "-" + sanitizeFileName(groupName) + ".txt";
        String content = buildGroupTextContent(title, groupId, groupName, messages, startTime, endTime);
        writeTextFile(response, fileName, content);
    }

    private boolean isSystemMessage(ImGroup msg) {
        String type = msg.getType() == null ? "" : msg.getType();
        return "fileUpload".equalsIgnoreCase(type) || "fileDelete".equalsIgnoreCase(type);
    }

    private boolean inTimeRange(String time, String startTime, String endTime) {
        if (time == null || time.trim().isEmpty()) {
            return false;
        }
        LocalDateTime msgTime = parseDateTime(time);
        if (msgTime == null) {
            return false;
        }
        LocalDateTime start = parseDateTime(startTime);
        LocalDateTime end = parseDateTime(endTime);
        if (start != null && msgTime.isBefore(start)) {
            return false;
        }
        return end == null || !msgTime.isAfter(end);
    }

    private LocalDateTime parseDateTime(String time) {
        if (time == null || time.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(time, TIME_FORMATTER);
        } catch (Exception ignore) {
            try {
                return LocalDateTime.parse(time + " 00:00:00", TIME_FORMATTER);
            } catch (Exception e) {
                return null;
            }
        }
    }

    private String buildSingleTextContent(String title, String fromUser, String toUser,
                                          List<ImSingle> messages, String startTime, String endTime) {
        StringBuilder sb = new StringBuilder();
        sb.append(title).append("\n");
        sb.append("导出时间: ").append(LocalDateTime.now().format(TIME_FORMATTER)).append("\n");
        sb.append("会话: ").append(fromUser).append(" <-> ").append(toUser).append("\n");
        sb.append("时间范围: ").append(displayRange(startTime, endTime)).append("\n");
        sb.append("消息总数: ").append(messages.size()).append("\n");
        sb.append("--------------------------------------------------\n");
        for (ImSingle msg : messages) {
            sb.append(formatSingleMessage(msg)).append("\n");
        }
        return sb.toString();
    }

    private String buildGroupTextContent(String title, Integer groupId, String groupName,
                                         List<ImGroup> messages, String startTime, String endTime) {
        StringBuilder sb = new StringBuilder();
        sb.append(title).append("\n");
        sb.append("导出时间: ").append(LocalDateTime.now().format(TIME_FORMATTER)).append("\n");
        sb.append("群聊: ").append(groupName).append(" (ID: ").append(groupId).append(")\n");
        sb.append("时间范围: ").append(displayRange(startTime, endTime)).append("\n");
        sb.append("消息总数: ").append(messages.size()).append("\n");
        sb.append("--------------------------------------------------\n");
        for (ImGroup msg : messages) {
            sb.append(formatGroupMessage(msg)).append("\n");
        }
        return sb.toString();
    }

    private String formatSingleMessage(ImSingle msg) {
        String time = msg.getTime() == null ? "-" : msg.getTime();
        String sender = msg.getFromuser() == null ? "未知用户" : msg.getFromuser();
        String content = normalizeContent(msg.getType(), msg.getContent());
        String suffix = buildSuffix(msg.getRecalled(), msg.getReplyUser());
        return "[" + time + "] " + sender + ": " + content + suffix;
    }

    private String formatGroupMessage(ImGroup msg) {
        String time = msg.getTime() == null ? "-" : msg.getTime();
        String sender = msg.getName() == null ? "系统" : msg.getName();
        String content = normalizeContent(msg.getType(), msg.getContent());
        String suffix = buildSuffix(msg.getRecalled(), msg.getReplyUser());
        return "[" + time + "] " + sender + ": " + content + suffix;
    }

    private String normalizeContent(String type, String content) {
        if (content == null || content.trim().isEmpty()) {
            return "[空消息]";
        }
        String plain = content.replaceAll("<[^>]+>", "").replace("&nbsp;", " ").trim();
        if ("img".equalsIgnoreCase(type)) {
            return "[图片] " + plain;
        }
        if ("file".equalsIgnoreCase(type) || "fileUpload".equalsIgnoreCase(type) || "fileDelete".equalsIgnoreCase(type)) {
            return "[文件] " + plain;
        }
        return plain;
    }

    private String buildSuffix(Integer recalled, String replyUser) {
        StringBuilder sb = new StringBuilder();
        if (recalled != null && recalled == 1) {
            sb.append(" [已撤回]");
        }
        if (replyUser != null && !replyUser.trim().isEmpty()) {
            sb.append(" [引用: ").append(replyUser).append("]");
        }
        return sb.toString();
    }

    private String displayRange(String startTime, String endTime) {
        String start = (startTime == null || startTime.trim().isEmpty()) ? "最早" : startTime;
        String end = (endTime == null || endTime.trim().isEmpty()) ? "最新" : endTime;
        return start + " ~ " + end;
    }

    private void writeTextFile(HttpServletResponse response, String fileName, String content) throws IOException {
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("text/plain;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);
        response.getOutputStream().write(content.getBytes(StandardCharsets.UTF_8));
        response.getOutputStream().flush();
    }

    private String sanitizeFileName(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "unknown";
        }
        return input.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
    }
}
