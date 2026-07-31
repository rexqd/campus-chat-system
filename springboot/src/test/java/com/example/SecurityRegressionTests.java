package com.example;

import com.example.common.CaptureConfig;
import com.example.common.AuthCookieService;
import com.example.common.JwtTokenUtils;
import com.example.common.MessageSanitizer;
import com.example.dao.ImSingleDao;
import com.example.dao.UserDao;
import com.example.entity.ImSingle;
import com.example.entity.User;
import com.example.exception.CustomException;
import com.example.service.ImSingleService;
import com.example.service.UserService;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import javax.servlet.http.Cookie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SecurityRegressionTests {
    @Mock
    private ImSingleDao imSingleDao;
    @InjectMocks
    private ImSingleService imSingleService;
    @Mock
    private UserDao userDao;
    @InjectMocks
    private UserService userService;

    @Test
    void messageHtmlIsConvertedToPlainText() {
        assertEquals("hello", MessageSanitizer.plainText("<img src=x onerror=alert(1)><b>hello</b>"));
        assertEquals("safe", MessageSanitizer.plainText("<script>alert(1)</script>safe"));
        assertEquals("safe", MessageSanitizer.plainText("&lt;script&gt;alert(1)&lt;/script&gt;safe"));
        assertEquals("text", MessageSanitizer.safeMessageType("statusChange"));
    }

    @Test
    void captchaCanOnlyBeConsumedOnce() {
        CaptureConfig.put("test-key", "abcd");
        assertEquals("abcd", CaptureConfig.consume("test-key"));
        assertNull(CaptureConfig.consume("test-key"));
    }

    @Test
    void userCannotRecallAnotherUsersMessage() {
        ImSingle message = new ImSingle();
        message.setId(7);
        message.setFromuser("STUDENT_alice");
        when(imSingleDao.selectByPrimaryKey(7)).thenReturn(message);

        assertThrows(CustomException.class,
                () -> imSingleService.recallMessage(7, "STUDENT_bob"));
    }

    @Test
    void newPasswordsAreNeverStoredAsPlainText() {
        User user = new User();
        user.setName("alice");
        user.setPassword("SafePass123");
        user.setRole("STUDENT");

        userService.add(user);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDao).insertSelective(captor.capture());
        String stored = captor.getValue().getPassword();
        org.junit.jupiter.api.Assertions.assertTrue(stored.startsWith("pbkdf2$"));
        org.junit.jupiter.api.Assertions.assertNotEquals("SafePass123", stored);
    }

    @Test
    void defaultWeakPasswordIsNotGenerated() {
        User user = new User();
        user.setName("alice");
        user.setRole("STUDENT");

        assertThrows(CustomException.class, () -> userService.add(user));
    }

    @Test
    void httpOnlyCookieIsPreferredOverLegacyTokenHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("token", "legacy-header-token");
        request.setCookies(new Cookie(JwtTokenUtils.AUTH_COOKIE_NAME, "cookie-token"));

        assertEquals("cookie-token", JwtTokenUtils.extractToken(request));

        AuthCookieService cookieService = new AuthCookieService();
        ReflectionTestUtils.setField(cookieService, "secure", false);
        ReflectionTestUtils.setField(cookieService, "sameSite", "Lax");
        MockHttpServletResponse response = new MockHttpServletResponse();
        cookieService.write(response, "signed-token");

        String setCookie = response.getHeader("Set-Cookie");
        org.junit.jupiter.api.Assertions.assertTrue(setCookie.contains("HttpOnly"));
        org.junit.jupiter.api.Assertions.assertTrue(setCookie.contains("SameSite=Lax"));
    }
}
