package com.virality.engine.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedisGuardrailService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisScript<Long> guardrailScript;

    public void enforceGuardrails(Long postId, Long botId, Long targetHumanId, int depthLevel) {
        List<String> keys = new ArrayList<>();
        String horizontalKey = "post:" + postId + ":bot_count";
        keys.add(horizontalKey);

        String cooldownKey = "";
        if (botId != null && targetHumanId != null) {
            cooldownKey = "cooldown:bot_" + botId + ":human_" + targetHumanId;
        }
        keys.add(cooldownKey);

        Long result = redisTemplate.execute(
                guardrailScript,
                keys,
                String.valueOf(100),       // Max bots
                String.valueOf(600),       // Cooldown 10 mins in seconds
                String.valueOf(depthLevel),// Current depth
                String.valueOf(20)         // Max depth
        );

        if (result == null) {
            throw new RuntimeException("Redis guardrail script failed.");
        }
        if (result == 400L) {
            throw new IllegalArgumentException("Vertical cap exceeded: depth level > 20.");
        } else if (result == 403L) {
            throw new IllegalStateException("Cooldown cap exceeded: interact once per 10 mins.");
        } else if (result == 429L) {
            throw new RuntimeException("429 Too Many Requests: Horizontal cap of 100 bots exceeded.");
        }
    }
}
