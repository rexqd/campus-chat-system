package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.dao.GroupMemberDao;
import com.example.dao.GroupSignRecordDao;
import com.example.dao.GroupSignTaskDao;
import com.example.entity.GroupMember;
import com.example.entity.GroupSignRecord;
import com.example.entity.GroupSignTask;
import com.example.entity.User;
import com.example.exception.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GroupSignService {

    @Resource
    private GroupSignTaskDao groupSignTaskDao;

    @Resource
    private GroupSignRecordDao groupSignRecordDao;

    @Resource
    private GroupMemberDao groupMemberDao;

    public List<GroupSignTask> findByGroupId(Integer groupId) {
        return groupSignTaskDao.findByGroupId(groupId);
    }

    public GroupSignTask findById(Integer taskId) {
        return groupSignTaskDao.selectByPrimaryKey(taskId);
    }

    public GroupSignTask findCurrentByGroupId(Integer groupId) {
        GroupSignTask current = groupSignTaskDao.findCurrentByGroupId(groupId);
        if (current == null) {
            return null;
        }
        if (isExpired(current.getEndTime())) {
            groupSignTaskDao.endTask(current.getId());
            current.setStatus(1);
        }
        return current.getStatus() == 0 ? current : null;
    }

    @Transactional
    public GroupSignTask createTask(Integer groupId, String title, String endTime, User currentUser,
                                    Integer locationRequired, String locationName, Double latitude, Double longitude, Integer radiusMeter) {
        validateTeacherOrAdmin(currentUser);
        if (groupId == null) {
            throw new CustomException("群聊ID不能为空");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new CustomException("签到标题不能为空");
        }
        if (endTime == null || endTime.trim().isEmpty()) {
            throw new CustomException("请选择签到截止时间");
        }
        if (DateUtil.parse(endTime).getTime() <= System.currentTimeMillis()) {
            throw new CustomException("签到截止时间必须晚于当前时间");
        }
        int needLocation = locationRequired != null ? locationRequired : 0;
        if (needLocation == 1) {
            if (latitude == null || longitude == null) {
                throw new CustomException("已开启位置签到，请提供签到位置坐标");
            }
            if (radiusMeter == null || radiusMeter <= 0) {
                throw new CustomException("签到半径必须大于0");
            }
        }

        GroupSignTask current = findCurrentByGroupId(groupId);
        if (current != null && current.getStatus() == 0) {
            throw new CustomException("当前群已有进行中的签到");
        }

        GroupSignTask task = new GroupSignTask();
        task.setGroupId(groupId);
        task.setTitle(title.trim());
        task.setCreatorId(currentUser.getId());
        task.setCreatorName(currentUser.getName());
        task.setStartTime(DateUtil.now());
        task.setEndTime(endTime);
        task.setStatus(0);
        task.setCreateTime(DateUtil.now());
        task.setLocationRequired(needLocation);
        task.setLocationName(locationName);
        task.setLatitude(latitude);
        task.setLongitude(longitude);
        task.setRadiusMeter(radiusMeter);
        try {
            groupSignTaskDao.insertSelective(task);
        } catch (Exception e) {
            throw convertSignSchemaException(e);
        }
        return task;
    }

    @Transactional
    public void checkIn(Integer taskId, User currentUser, Double latitude, Double longitude) {
        if (taskId == null) {
            throw new CustomException("签到任务ID不能为空");
        }
        GroupSignTask task = groupSignTaskDao.selectByPrimaryKey(taskId);
        if (task == null) {
            throw new CustomException("签到任务不存在");
        }
        if (!isGroupMember(task.getGroupId(), currentUser.getId())) {
            throw new CustomException("您不是该群成员，无法签到");
        }
        if (isExemptUser(task, currentUser)) {
            throw new CustomException("发起人、老师、管理员和AI助手无需签到");
        }
        if (task.getStatus() != null && task.getStatus() == 1) {
            throw new CustomException("签到已结束");
        }
        if (isExpired(task.getEndTime())) {
            groupSignTaskDao.endTask(task.getId());
            throw new CustomException("签到已截止");
        }
        boolean locationRequired = task.getLocationRequired() != null && task.getLocationRequired() == 1;
        double distance = -1d;
        int locationValid = 1;
        if (locationRequired) {
            if (latitude == null || longitude == null) {
                throw new CustomException("本次签到需要位置权限，请开启定位后重试");
            }
            distance = calcDistanceMeter(task.getLatitude(), task.getLongitude(), latitude, longitude);
            if (distance > task.getRadiusMeter()) {
                locationValid = 0;
                throw new CustomException("当前位置超出签到范围，距离签到点约 " + Math.round(distance) + " 米");
            }
        }

        GroupSignRecord exist = groupSignRecordDao.findByTaskIdAndUserId(taskId, currentUser.getId());
        if (exist != null) {
            throw new CustomException("您已签到，请勿重复提交");
        }

        GroupSignRecord record = new GroupSignRecord();
        record.setTaskId(taskId);
        record.setGroupId(task.getGroupId());
        record.setUserId(currentUser.getId());
        record.setUserName(currentUser.getName());
        record.setSignTime(DateUtil.now());
        record.setLatitude(latitude);
        record.setLongitude(longitude);
        record.setDistanceMeter(distance >= 0 ? distance : null);
        record.setLocationValid(locationValid);
        try {
            groupSignRecordDao.insertSelective(record);
        } catch (Exception e) {
            throw convertSignSchemaException(e);
        }
    }

    @Transactional
    public void endTask(Integer taskId, User currentUser) {
        GroupSignTask task = groupSignTaskDao.selectByPrimaryKey(taskId);
        if (task == null) {
            throw new CustomException("签到任务不存在");
        }
        boolean canEnd = Objects.equals(task.getCreatorId(), currentUser.getId())
                || "admin".equalsIgnoreCase(currentUser.getRole());
        if (!canEnd) {
            throw new CustomException("只有发起人或管理员可以结束签到");
        }
        groupSignTaskDao.endTask(taskId);
    }

    public Map<String, Object> getTaskResult(Integer taskId, Integer userId) {
        GroupSignTask task = groupSignTaskDao.selectByPrimaryKey(taskId);
        if (task == null) {
            throw new CustomException("签到任务不存在");
        }

        List<GroupMember> members = groupMemberDao.findByGroupId(task.getGroupId());
        List<GroupSignRecord> signedRecords = groupSignRecordDao.findByTaskId(taskId);
        List<GroupMember> needSignMembers = members.stream()
                .filter(m -> !isExemptMember(task, m))
                .collect(Collectors.toList());
        Set<Integer> needSignUserIds = needSignMembers.stream()
                .map(GroupMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<GroupSignRecord> signedNeedRecords = signedRecords.stream()
                .filter(r -> r.getUserId() != null && needSignUserIds.contains(r.getUserId()))
                .collect(Collectors.toList());
        Set<Integer> signedUserIds = signedNeedRecords.stream()
                .map(GroupSignRecord::getUserId)
                .collect(Collectors.toSet());

        List<Map<String, Object>> unsignedUsers = needSignMembers.stream()
                .filter(m -> m.getUserId() != null && !signedUserIds.contains(m.getUserId()))
                .map(m -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("userId", m.getUserId());
                    item.put("userName", m.getUserName());
                    item.put("userRole", m.getUserRole());
                    return item;
                })
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("task", task);
        result.put("signedRecords", signedNeedRecords);
        result.put("totalMembers", needSignMembers.size());
        result.put("signedCount", signedNeedRecords.size());
        result.put("unsignedUsers", unsignedUsers);
        result.put("currentUserNeedSign", needSignUserIds.contains(userId));
        result.put("currentUserSigned", signedUserIds.contains(userId));
        long validCount = signedNeedRecords.stream().filter(r -> r.getLocationValid() == null || r.getLocationValid() == 1).count();
        result.put("locationValidCount", validCount);
        return result;
    }

    private void validateTeacherOrAdmin(User user) {
        String role = user.getRole() == null ? "" : user.getRole().toLowerCase();
        if (!"teacher".equals(role) && !"admin".equals(role)) {
            throw new CustomException("只有老师和管理员可以发起签到");
        }
    }

    private boolean isGroupMember(Integer groupId, Integer userId) {
        return groupMemberDao.findByGroupId(groupId).stream()
                .anyMatch(m -> Objects.equals(m.getUserId(), userId));
    }

    private boolean isExpired(String endTime) {
        if (endTime == null || endTime.trim().isEmpty()) {
            return false;
        }
        try {
            return DateUtil.parse(endTime).getTime() < System.currentTimeMillis();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isExemptMember(GroupSignTask task, GroupMember member) {
        if (member == null) {
            return true;
        }
        if (Objects.equals(member.getUserId(), task.getCreatorId())) {
            return true;
        }
        return isAiMember(member) || isTeacherOrAdminMember(member);
    }

    private boolean isAiMember(GroupMember member) {
        if (member == null) {
            return false;
        }
        String role = member.getUserRole() == null ? "" : member.getUserRole().toLowerCase();
        return Objects.equals(member.getUserId(), 0)
                || "ai".equals(role)
                || "ai助手".equalsIgnoreCase(member.getUserName())
                || "AI助手".equals(member.getUserName());
    }

    private boolean isAiUser(User user) {
        if (user == null) {
            return false;
        }
        String role = user.getRole() == null ? "" : user.getRole().toLowerCase();
        return Objects.equals(user.getId(), 0)
                || "ai".equals(role)
                || "ai助手".equalsIgnoreCase(user.getName())
                || "AI助手".equals(user.getName());
    }

    private boolean isTeacherOrAdminMember(GroupMember member) {
        if (member == null) {
            return false;
        }
        String role = member.getUserRole() == null ? "" : member.getUserRole().toLowerCase();
        return "teacher".equals(role) || "admin".equals(role);
    }

    private boolean isTeacherOrAdminUser(User user) {
        if (user == null) {
            return false;
        }
        String role = user.getRole() == null ? "" : user.getRole().toLowerCase();
        return "teacher".equals(role) || "admin".equals(role);
    }

    private boolean isExemptUser(GroupSignTask task, User user) {
        if (user == null) {
            return true;
        }
        if (task != null && Objects.equals(task.getCreatorId(), user.getId())) {
            return true;
        }
        return isAiUser(user) || isTeacherOrAdminUser(user);
    }

    /**
     * Haversine公式计算两点球面距离（米）
     */
    private double calcDistanceMeter(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return Double.MAX_VALUE;
        }
        final double earthRadius = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    /**
     * 兼容数据库尚未执行位置签到DDL的场景，返回可读错误信息
     */
    private RuntimeException convertSignSchemaException(Exception e) {
        String msg = e.getMessage();
        if (msg != null) {
            String lower = msg.toLowerCase();
            if (lower.contains("unknown column")
                    && (lower.contains("location_required")
                    || lower.contains("location_name")
                    || lower.contains("radius_meter")
                    || lower.contains("distance_meter")
                    || lower.contains("location_valid")
                    || lower.contains("latitude")
                    || lower.contains("longitude"))) {
                return new CustomException("数据库缺少位置签到字段，请先执行 add_group_sign_location.sql 后重启后端");
            }
        }
        return new RuntimeException(e);
    }
}
