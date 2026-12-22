package com.codehive.homework.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 轻量级 JWT（HS256）工具：仅依赖 JDK 加密与 Jackson，不引入额外安全框架。
 */
@Component
public class JwtUtil {

    private static final Base64.Encoder URL_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DEC = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final byte[] secret;
    private final long expireHours;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-hours:12}") long expireHours) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expireHours = expireHours;
    }

    public record Claims(Long uid, String role) {
    }

    public String createToken(Long uid, String role) {
        try {
            String header = URL_ENC.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("uid", uid);
            payload.put("role", role);
            payload.put("exp", System.currentTimeMillis() / 1000 + expireHours * 3600);
            String body = URL_ENC.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signInput = header + "." + body;
            String signature = URL_ENC.encodeToString(hmac(signInput));
            return signInput + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("生成令牌失败", e);
        }
    }

    public Claims parse(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String signInput = parts[0] + "." + parts[1];
            String expected = URL_ENC.encodeToString(hmac(signInput));
            if (!constantTimeEquals(expected, parts[2])) {
                return null;
            }
            JsonNode node = objectMapper.readTree(URL_DEC.decode(parts[1]));
            long exp = node.path("exp").asLong();
            if (exp < System.currentTimeMillis() / 1000) {
                return null;
            }
            return new Claims(node.path("uid").asLong(), node.path("role").asText());
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmac(String input) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }
}