package com.example.common;

import com.example.exception.CustomException;
import org.springframework.web.util.HtmlUtils;

import java.util.Set;

/** 聊天消息统一按纯文本保存，防止绕过前端直接写入危险 HTML。 */
public final class MessageSanitizer {
    private static final int MAX_MESSAGE_LENGTH = 5000;
    private static final Set<String> ALLOWED_MESSAGE_TYPES = Set.of("text", "img", "file");

    private MessageSanitizer() {
    }

    public static String plainText(String input) {
        if (input == null) {
            return "";
        }
        String result = HtmlUtils.htmlUnescape(input)
                .replaceAll("(?is)<script[^>]*>.*?</script>", "")
                .replaceAll("(?is)<style[^>]*>.*?</style>", "")
                .replaceAll("(?s)<[^>]*>", "")
                .replaceAll("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]", "")
                .trim();
        if (result.length() > MAX_MESSAGE_LENGTH) {
            throw new CustomException("消息长度不能超过" + MAX_MESSAGE_LENGTH + "个字符");
        }
        return result;
    }

    public static String safeMessageType(String type) {
        String normalized = type == null ? "text" : type.trim().toLowerCase();
        return ALLOWED_MESSAGE_TYPES.contains(normalized) ? normalized : "text";
    }
}
