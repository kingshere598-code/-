package com.examwall.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/ai")
@CrossOrigin // 解决跨域
public class AiController {

    // ⚠️ 记得换成你的真实 API KEY ！！！
    private final String API_KEY = "sk-1dca175901a74a9e938b359c97439ac8";

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatAi(@RequestBody Map<String, String> payload) {
        SseEmitter emitter = new SseEmitter(120000L);
        String question = payload.get("question");

        new Thread(() -> {
            try {
                System.out.println("========== [AI 助教] 开始呼叫 DeepSeek ==========");
                ObjectMapper mapper = new ObjectMapper();

                ObjectNode rootNode = mapper.createObjectNode();
                rootNode.put("model", "deepseek-chat");
                rootNode.put("stream", true);
                ArrayNode messages = rootNode.putArray("messages");

                ObjectNode sysMsg = messages.addObject();
                sysMsg.put("role", "system");
                sysMsg.put("content", "你是一位非常温柔、专业的考研辅导老师。如果学生遇到难题，请一步步引导他们思考，给出详细的解析过程。排版要清晰美观。");

                ObjectNode usrMsg = messages.addObject();
                usrMsg.put("role", "user");
                usrMsg.put("content", question);

                String requestBody = mapper.writeValueAsString(rootNode);

                URL url = new URL("https://api.deepseek.com/chat/completions");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(60000);

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = requestBody.getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                System.out.println("[AI 助教] 收到 DeepSeek 响应状态码: " + responseCode);

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    emitter.send(Collections.singletonMap("text", "⚠️ 呼叫失败，DeepSeek 接口异常，状态码: " + responseCode));
                    emitter.send(SseEmitter.event().name("finish").data("DONE"));
                    emitter.complete();
                    return;
                }

                // ================= 核心修复：使用 BufferedReader 解决流缓冲卡顿 =================
                InputStream inputStream = conn.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"));
                String line;

                while ((line = reader.readLine()) != null) {
                    // 兼容带空格和不带空格的格式
                    if (line.startsWith("data:")) {
                        String jsonStr = line.substring(5).trim();
                        if (jsonStr.equals("[DONE]")) break;

                        try {
                            JsonNode node = mapper.readTree(jsonStr);
                            JsonNode choices = node.get("choices");
                            if (choices != null && choices.size() > 0) {
                                JsonNode delta = choices.get(0).get("delta");
                                if (delta != null && delta.has("content")) {
                                    String content = delta.get("content").asText();
                                    // 实时推给前端
                                    emitter.send(Collections.singletonMap("text", content));
                                }
                            }
                        } catch (Exception e) {
                            // 忽略不完整的 JSON 行解析错误
                        }
                    }
                }
                reader.close();
                // =========================================================================

                System.out.println("========== [AI 助教] 问答顺利结束 ==========");
                emitter.send(SseEmitter.event().name("finish").data("DONE"));
                emitter.complete();
            } catch (Exception e) {
                System.err.println("[AI 助教] 发生异常: " + e.getMessage());
                try {
                    emitter.send(Collections.singletonMap("text", "\n\n⚠️ 网络超时，AI助教暂不可用"));
                    emitter.send(SseEmitter.event().name("finish").data("DONE"));
                    emitter.complete();
                } catch (Exception ignored) {}
            }
        }).start();

        return emitter;
    }
}