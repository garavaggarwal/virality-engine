package com.virality.engine;

import com.virality.engine.domain.Bot;
import com.virality.engine.domain.Post;
import com.virality.engine.domain.User;
import com.virality.engine.repository.ActorRepository;
import com.virality.engine.repository.PostRepository;
import com.virality.engine.service.CommentService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class EngineApplicationTests {

    @Autowired
    private ActorRepository actorRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private CommentService commentService;

    // Disabled to prevent build failures during CI where Redis/Postgres may not be running.
    // Ensure you have `docker-compose up -d` running before executing this manually.
    @Test
    @Disabled("Requires active Redis and Postgres instances")
    void testConcurrentBotRepliesAndHorizontalCap() throws InterruptedException {
        // Setup User and Post
        User user = new User();
        user.setUsername("human_target");
        actorRepository.save(user);

        Post post = new Post();
        post.setAuthor(user);
        post.setContent("Test post for bots!");
        postRepository.save(post);

        // Setup 200 Bots
        List<Bot> bots = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            Bot bot = new Bot();
            bot.setName("SpamBot_" + i);
            bots.add(actorRepository.save(bot));
        }

        ExecutorService executor = Executors.newFixedThreadPool(200);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch completed = new CountDownLatch(200);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger rejectedCount = new AtomicInteger(0);

        for (Bot bot : bots) {
            executor.submit(() -> {
                try {
                    latch.await(); // Wait for all threads to be ready
                    commentService.addComment(post.getId(), bot.getId(), "Spam!", 1);
                    successCount.incrementAndGet();
                } catch (RuntimeException e) {
                    if (e.getMessage().contains("429")) {
                        rejectedCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    completed.countDown();
                }
            });
        }

        // Unleash the 200 bots at the exact same millisecond
        latch.countDown();
        completed.await();

        // Verification
        System.out.println("Successful Bot Comments: " + successCount.get());
        System.out.println("Rejected Bot Comments: " + rejectedCount.get());

        assertEquals(100, successCount.get(), "Horizontal cap must perfectly stop at 100");
        assertEquals(100, rejectedCount.get(), "The remaining 100 bots must be rejected");
    }
}
