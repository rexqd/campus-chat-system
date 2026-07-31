package com.example.common;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Dict;
import cn.hutool.json.JSONUtil;
import com.example.entity.GroupMember;
import com.example.entity.ImGroup;
import com.example.entity.User;
import com.example.service.AiChatService;
import com.example.service.ChatGroupService;
import com.example.service.ImGroupService;
import com.example.service.UserService;
import com.example.service.WebSocketTicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.websocket.CloseReason;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 群聊 WebSocket。发送者和群成员关系均由服务端确认。
 */
@ServerEndpoint(value = "/imserver/{ticket}")
@Component
public class WebSocketServer implements InitializingBean {
    private static final Logger log = LoggerFactory.getLogger(WebSocketServer.class);
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<String, User> SESSION_USERS = new ConcurrentHashMap<>();
    private static final ExecutorService AI_EXECUTOR = Executors.newFixedThreadPool(4);

    @Resource
    private ImGroupService imGroupService;
    @Resource
    private UserService userService;
    @Resource
    private AiChatService aiChatService;
    @Resource
    private ChatGroupService chatGroupService;
    @Resource
    private WebSocketTicketService webSocketTicketService;

    private static ImGroupService staticImGroupService;
    private static UserService staticUserService;
    private static AiChatService staticAiChatService;
    private static ChatGroupService staticChatGroupService;
    private static WebSocketTicketService staticWebSocketTicketService;

    @OnOpen
    public void onOpen(Session session, @PathParam("ticket") String ticket) throws IOException {
        User user = staticWebSocketTicketService == null ? null : staticWebSocketTicketService.consume(ticket);
        if (user == null) {
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }
        SESSIONS.put(session.getId(), session);
        SESSION_USERS.put(session.getId(), user);
        if (!"INVISIBLE".equalsIgnoreCase(user.getStatus())) {
            user.setStatus("ONLINE");
            staticUserService.update(user);
        }
        broadcastPresence();
    }

    @OnClose
    public void onClose(Session session) {
        User user = SESSION_USERS.remove(session.getId());
        SESSIONS.remove(session.getId());
        if (user != null && !hasAnotherSession(user.getId()) && !"INVISIBLE".equalsIgnoreCase(user.getStatus())) {
            user.setStatus("OFFLINE");
            staticUserService.update(user);
        }
        broadcastPresence();
    }

    @OnMessage
    public void onMessage(String message, Session fromSession) throws IOException {
        User sender = SESSION_USERS.get(fromSession.getId());
        if (sender == null) {
            fromSession.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }

        Dict envelope = JSONUtil.toBean(message, Dict.class);
        String eventType = envelope.getStr("type");
        if ("statusChange".equals(eventType)) {
            updateOwnStatus(sender, envelope.getStr("status"));
            return;
        }
        if ("recall".equals(eventType)) {
            relayRecall(envelope.getInt("id"), sender);
            return;
        }
        if ("fileUpload".equals(eventType) || "fileDelete".equals(eventType)) {
            Integer groupId = envelope.getInt("groupId");
            if (staticChatGroupService.isGroupMember(groupId, sender.getId())) {
                envelope.set("uploader", sender.getName());
                sendToGroup(groupId, JSONUtil.toJsonStr(envelope));
            }
            return;
        }

        ImGroup groupMessage = JSONUtil.toBean(message, ImGroup.class);
        Integer groupId = groupMessage.getGroupId();
        if (groupId == null || !staticChatGroupService.isGroupMember(groupId, sender.getId())) {
            sendError(fromSession, "您不是该群成员");
            return;
        }
        GroupMember member = staticChatGroupService.getGroupMember(groupId, sender.getId());
        if (member != null && Integer.valueOf(1).equals(member.getIsMuted())) {
            sendError(fromSession, "您已被禁言");
            return;
        }

        groupMessage.setId(null);
        groupMessage.setContent(MessageSanitizer.plainText(groupMessage.getContent()));
        groupMessage.setReplyContent(MessageSanitizer.plainText(groupMessage.getReplyContent()));
        groupMessage.setType(MessageSanitizer.safeMessageType(groupMessage.getType()));
        groupMessage.setName(sender.getName());
        groupMessage.setAvatar(sender.getAvatar());
        groupMessage.setTime(DateUtil.now());
        groupMessage.setRecalled(0);
        staticImGroupService.add(groupMessage);
        sendToGroup(groupId, JSONUtil.toJsonStr(groupMessage));

        if (groupMessage.getMentionedUsers() != null && groupMessage.getMentionedUsers().contains("AI助手")) {
            AI_EXECUTOR.submit(() -> sendAiReply(groupMessage));
        }
    }

    private void sendAiReply(ImGroup source) {
        try {
            String question = staticAiChatService.extractQuestion(source.getContent());
            String sessionKey = "group:" + source.getGroupId() + ":user:" + source.getName();
            String reply = staticAiChatService.chat(sessionKey, question);
            ImGroup aiMessage = new ImGroup();
            aiMessage.setName("AI助手");
            aiMessage.setAvatar("ai-avatar");
            aiMessage.setContent(reply);
            aiMessage.setType("text");
            aiMessage.setTime(DateUtil.now());
            aiMessage.setGroupId(source.getGroupId());
            aiMessage.setRecalled(0);
            staticImGroupService.add(aiMessage);
            sendToGroup(source.getGroupId(), JSONUtil.toJsonStr(aiMessage));
        } catch (Exception e) {
            log.error("AI group reply failed", e);
        }
    }

    private void relayRecall(Integer messageId, User sender) {
        if (messageId == null) {
            return;
        }
        ImGroup original = staticImGroupService.findById(messageId);
        if (original == null || !sender.getName().equals(original.getName()) || !Integer.valueOf(1).equals(original.getRecalled())) {
            return;
        }
        sendToGroup(original.getGroupId(), JSONUtil.toJsonStr(Dict.create().set("type", "recall").set("id", messageId)));
    }

    private void updateOwnStatus(User user, String status) {
        if (!"ONLINE".equals(status) && !"BUSY".equals(status) && !"INVISIBLE".equals(status)) {
            return;
        }
        user.setStatus(status);
        staticUserService.update(user);
        broadcastPresence();
    }

    private static void sendToGroup(Integer groupId, String message) {
        SESSION_USERS.forEach((sessionId, user) -> {
            if (staticChatGroupService.isGroupMember(groupId, user.getId())) {
                Session session = SESSIONS.get(sessionId);
                if (session != null && session.isOpen()) {
                    session.getAsyncRemote().sendText(message);
                }
            }
        });
    }

    private static void broadcastPresence() {
        Map<Integer, Dict> users = new ConcurrentHashMap<>();
        SESSION_USERS.values().forEach(user -> users.put(user.getId(), Dict.create()
                .set("id", user.getId())
                .set("name", user.getName())
                .set("avatar", user.getAvatar())
                .set("status", user.getStatus())));
        String message = JSONUtil.toJsonStr(Dict.create().set("users", users.values()));
        SESSIONS.values().forEach(session -> {
            if (session.isOpen()) {
                session.getAsyncRemote().sendText(message);
            }
        });
    }

    private static boolean hasAnotherSession(Integer userId) {
        return SESSION_USERS.values().stream().anyMatch(user -> userId.equals(user.getId()));
    }

    private void sendError(Session session, String error) {
        if (session != null && session.isOpen()) {
            session.getAsyncRemote().sendText(JSONUtil.toJsonStr(Dict.create().set("type", "error").set("message", error)));
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.warn("Group WebSocket error, session={}", session == null ? "-" : session.getId(), error);
    }

    @Override
    public void afterPropertiesSet() {
        staticImGroupService = imGroupService;
        staticUserService = userService;
        staticAiChatService = aiChatService;
        staticChatGroupService = chatGroupService;
        staticWebSocketTicketService = webSocketTicketService;
    }
}
