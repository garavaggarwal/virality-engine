package com.virality.engine.service;

import com.virality.engine.domain.Actor;
import com.virality.engine.domain.Post;
import com.virality.engine.repository.ActorRepository;
import com.virality.engine.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final ActorRepository actorRepository;
    private final ViralityService viralityService;
    private final NotificationService notificationService;
    private final RedisGuardrailService guardrailService;

    @Transactional
    public Post createPost(Long authorId, String content) {
        Actor author = actorRepository.findById(authorId)
                .orElseThrow(() -> new IllegalArgumentException("Author not found"));
                
        Post post = new Post();
        post.setAuthor(author);
        post.setContent(content);
        return postRepository.save(post);
    }

    @Transactional
    public void likePost(Long postId, Long actorId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));
        Actor actor = actorRepository.findById(actorId)
                .orElseThrow(() -> new IllegalArgumentException("Actor not found"));

        if ("USER".equals(actor.getType())) {
            viralityService.incrementScore(postId, 20); // Human Like
        } else if ("BOT".equals(actor.getType())) {
            // Check guardrails for Bot Like if required, although spec says "Bot Reply = +1", "When a bot interacts...".
            // Let's assume bot likes also trigger notification.
            if ("USER".equals(post.getAuthor().getType())) {
                notificationService.notifyUser(post.getAuthor().getId(), "Bot " + actor.getId() + " liked your post.");
            }
        }
    }
}
