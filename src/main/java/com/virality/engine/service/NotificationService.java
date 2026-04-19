package com.virality.engine.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final RedisTemplate<String, Object> redisTemplate;

    public void notifyUser(Long userId, String message) {
        String cooldownKey = "user:" + userId + ":notif_cooldown";
        String pendingKey = "user:" + userId + ":pending_notifs";

        Boolean isCooldownActive = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(isCooldownActive)) {
            // Push to pending list
            redisTemplate.opsForList().rightPush(pendingKey, message);
        } else {
            // Send immediate push notification
            log.info("Push Notification Sent to User {}: {}", userId, message);
            // Set 15 min cooldown
            redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofMinutes(15));
        }
    }

    @Scheduled(fixedRate = 300000) // 5 minutes
    public void sweepPendingNotifications() {
        // Find all users with pending notifications
        // Note: In a large production set, we should use SCAN instead of KEYS
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");
        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String pendingKey : keys) {
            // Extract userId from "user:{id}:pending_notifs"
            String userId = pendingKey.split(":")[1];
            
            Long count = redisTemplate.opsForList().size(pendingKey);
            if (count != null && count > 0) {
                // Determine summarize message
                Object firstMessage = redisTemplate.opsForList().index(pendingKey, 0);
                
                // Clear the list
                redisTemplate.delete(pendingKey);

                if (count == 1) {
                    log.info("Summarized Push Notification: User {}: {}", userId, firstMessage);
                } else {
                    log.info("Summarized Push Notification: User {}: {} and {} others interacted with your posts.", 
                             userId, extractTriggerActor(firstMessage), count - 1);
                }
            }
        }
    }
    
    private String extractTriggerActor(Object firstMessageObject) {
        if (firstMessageObject == null) return "Someone";
        String message = firstMessageObject.toString();
        if(message.startsWith("Bot ")) {
             return message.split(" ")[1];
        } else if (message.startsWith("User ")) {
            return message.split(" ")[1];
        }
        return "Someone";
    }
}
