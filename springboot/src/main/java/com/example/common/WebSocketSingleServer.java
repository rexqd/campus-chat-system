package com.example.common;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Dict;
import cn.hutool.json.JSONUtil;
import com.example.entity.ImSingle;
import com.example.entity.User;
import com.example.service.AiChatService;
import com.example.service.ImSingleService;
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
 * 单聊 WebSocket。连接必须携带有效 token，发送者身份由服务端覆盖。
 */
@ServerEndpoint(value = "/imserverSingle/{ticket}")
@Component
public class WebSocketSingleServer implements InitializingBean {
    private static final Logger log = LoggerFactory.getLogger(WebSocketSingleServer.class);
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<String, User> SESSION_USERS = new ConcurrentHashMap<>();
    private static final ExecutorService AI_EXECUTOR = Executors.newFixedThreadPool(4);

    @Resource
    private ImSingleService imSingleService;
    @Resource
    private AiChatService aiChatService;
    @Resource
    private UserService userService;
    @Resource
    private WebSocketTicketService webSocketTicketService;

    private static ImSingleService staticImSingleService;
    private static AiChatService staticAiChatService;
    private static UserService staticUserService;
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
        log.info("[single-open] userId={}, online={}", user.getId(), SESSIONS.size());
    }

    @OnClose
    public void onClose(Session session) {
        SESSIONS.remove(session.getId());
        SESSION_USERS.remove(session.getId());
    }

    @OnMessage
    public void onMessage(String message, Session fromSession) throws IOException {
        User sender = SESSION_USERS.get(fromSession.getId());
        if (sender == null) {
            fromSession.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }

        Dict envelope = JSONUtil.toBean(message, Dict.class);
        if ("recall".equals(envelope.getStr("type"))) {
            relayRecall(envelope.getInt("id"), sender);
            return;
        }

        ImSingle chat = JSONUtil.toBean(message, ImSingle.class);
        String senderIdentity = identity(sender);
        if (chat.getTouser() == null || chat.getTouser().trim().isEmpty()) {
            return;
        }
        User recipient = findUserByIdentity(chat.getTouser());
        if (recipient == null) {
            return;
        }
        chat.setId(null);
        chat.setContent(MessageSanitizer.plainText(chat.getContent()));
        chat.setReplyContent(MessageSanitizer.plainText(chat.getReplyContent()));
        chat.setType(MessageSanitizer.safeMessageType(chat.getType()));
        chat.setFromuser(senderIdentity);
        chat.setFromavatar(sender.getAvatar());
        chat.setTime(DateUtil.now());
        chat.setReaded(0);
        chat.setRecalled(0);
        staticImSingleService.add(chat);
        sendToIdentity(senderIdentity, JSONUtil.toJsonStr(chat));
        sendToIdentity(chat.getTouser(), JSONUtil.toJsonStr(chat));

        if ("AI_AI助手".equalsIgnoreCase(chat.getTouser())) {
            AI_EXECUTOR.submit(() -> sendAiReply(sender, chat));
        }
    }

    private void sendAiReply(User recipient, ImSingle userMessage) {
        try {
            String question = staticAiChatService.extractQuestion(userMessage.getContent());
            String reply = staticAiChatService.chat("single:user:" + recipient.getId(), question);
            ImSingle aiMessage = new ImSingle();
            aiMessage.setFromuser("AI_AI助手");
            aiMessage.setFromavatar("ai-avatar");
            aiMessage.setTouser(identity(recipient));
            aiMessage.setToavatar(recipient.getAvatar());
            aiMessage.setContent(reply);
            aiMessage.setType("text");
            aiMessage.setTime(DateUtil.now());
            aiMessage.setReaded(0);
            aiMessage.setRecalled(0);
            staticImSingleService.add(aiMessage);
            sendToIdentity(identity(recipient), JSONUtil.toJsonStr(aiMessage));
        } catch (Exception e) {
            log.error("AI private reply failed", e);
        }
    }

    private void relayRecall(Integer messageId, User sender) {
        if (messageId == null) {
            return;
        }
        ImSingle original = staticImSingleService.findById(messageId);
        if (original == null || !identity(sender).equals(original.getFromuser()) || !Integer.valueOf(1).equals(original.getRecalled())) {
            return;
        }
        String event = JSONUtil.toJsonStr(Dict.create().set("type", "recall").set("id", messageId));
        sendToIdentity(original.getFromuser(), event);
        sendToIdentity(original.getTouser(), event);
    }

    private static String identity(User user) {
        return (user.getRole() == null ? "USER" : user.getRole().toUpperCase()) + "_" + user.getName();
    }

    private static User findUserByIdentity(String identity) {
        int separator = identity == null ? -1 : identity.indexOf('_');
        if (separator < 1 || separator == identity.length() - 1) {
            return null;
        }
        String role = identity.substring(0, separator);
        String name = identity.substring(separator + 1);
        User user = staticUserService.findByName(name);
        if (user == null || user.getRole() == null || !role.equalsIgnoreCase(user.getRole())) {
            return null;
        }
        return user;
    }

    private static void sendToIdentity(String identity, String message) {
        SESSION_USERS.forEach((sessionId, user) -> {
            if (identity(user).equals(identity)) {
                Session session = SESSIONS.get(sessionId);
                if (session != null && session.isOpen()) {
                    session.getAsyncRemote().sendText(message);
                }
            }
        });
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.warn("Private WebSocket error, session={}", session == null ? "-" : session.getId(), error);
    }

    @Override
    public void afterPropertiesSet() {
        staticImSingleService = imSingleService;
        staticAiChatService = aiChatService;
        staticUserService = userService;
        staticWebSocketTicketService = webSocketTicketService;
    }
}
