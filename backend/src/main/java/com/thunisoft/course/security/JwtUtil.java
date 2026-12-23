package com.thunisoft.course.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 手写 JWT（HS256），避免额外依赖。
 * token = base64url(header) + "." + base64url(payload) + "." + base64url(sig)
 * payload: {"uid":1,"un":"admin","role":"ADMIN","tid":null,"sid":null,"exp":<epochSecond>}
 */
@Slf4j
@Component
public class JwtUtil {

    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expire-hours:8}")
    private long expireHours;

    private static String b64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] unb64(String s) {
        return Base64.getUrlDecoder().decode(s);
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return b64(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("JWT 签名失败", e);
        }
    }

    public String create(CurrentUser u) {
        long exp = System.currentTimeMillis() / 1000 + expireHours * 3600;
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"uid\":").append(u.getUserId()).append(",");
        sb.append("\"un\":\"").append(u.getUsername()).append("\",");
        sb.append("\"role\":\"").append(u.getRole()).append("\",");
        sb.append("\"tid\":").append(u.getTeacherId() == null ? "null" : u.getTeacherId()).append(",");
        sb.append("\"sid\":").append(u.getStudentId() == null ? "null" : u.getStudentId()).append(",");
        sb.append("\"exp\":").append(exp).append("}");
        String payload = b64(sb.toString().getBytes(StandardCharsets.UTF_8));
        String head = b64(HEADER.getBytes(StandardCharsets.UTF_8));
        return head + "." + payload + "." + sign(head + "." + payload);
    }

    /** 校验签名与过期时间，返回当前用户；失败返回 null */
    public CurrentUser parse(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String expected = sign(parts[0] + "." + parts[1]);
            if (!expected.equals(parts[2])) {
                return null;
            }
            String json = new String(unb64(parts[1]), StandardCharsets.UTF_8);
            CurrentUser u = new CurrentUser();
            u.setUserId(readLong(json, "uid"));
            u.setUsername(readStr(json, "un"));
            u.setRole(readStr(json, "role"));
            u.setTeacherId(readLong(json, "tid"));
            u.setStudentId(readLong(json, "sid"));
            Long exp = readLong(json, "exp");
            if (exp == null || exp * 1000 < System.currentTimeMillis()) {
                return null;
            }
            return u;
        } catch (Exception e) {
            log.debug("解析 token 失败", e);
            return null;
        }
    }

    private String readStr(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int i = json.indexOf(marker);
        if (i < 0) {
            return null;
        }
        int from = i + marker.length();
        int to = json.indexOf('"', from);
        return to < 0 ? null : json.substring(from, to);
    }

    private Long readLong(String json, String key) {
        String marker = "\"" + key + "\":";
        int i = json.indexOf(marker);
        if (i < 0) {
            return null;
        }
        int from = i + marker.length();
        int to = from;
        while (to < json.length() && (Character.isDigit(json.charAt(to)) || json.charAt(to) == '-')) {
            to++;
        }
        if (to == from) {
            return null;
        }
        return Long.parseLong(json.substring(from, to));
    }
}
