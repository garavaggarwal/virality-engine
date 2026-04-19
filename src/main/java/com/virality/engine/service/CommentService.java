package com.virality.engine.service;

import com.virality.engine.domain.Actor;
import com.virality.engine.domain.Comment;
import com.virality.engine.domain.Post;
import com.virality.engine.repository.ActorRepository;
import com.virality.engine.repository.CommentRepository;
import com.virality.engine.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final ActorRepository actorRepository;
    private final RedisGuardrailService guardrailService;
    private final ViralityService viralityService;
    private final NotificationService notificationService;

    @Transactional
    public Comment addComment(Long postId, Long authorId, String content, Integer depthLevel) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));
        Actor author = actorRepository.findById(authorId)
                .orElseThrow(() -> new IllegalArgumentException("Author not found"));

        if (depthLevel == null) {
            depthLevel = 1;
        }

        if ("BOT".equals(author.getType())) {
            Long targetHumanId = null;
            if ("USER".equals(post.getAuthor().getType())) {
                targetHumanId = post.getAuthor().getId();
            }

            // 1. Guardrails
            guardrailService.enforceGuardrails(postId, author.getId(), targetHumanId, depthLevel);

            // 2. Virality Score (Bot Reply = +1)
            viralityService.incrementScore(postId, 1);

            // 3. Notification
            if (targetHumanId != null) {
                notificationService.notifyUser(targetHumanId, "Bot " + author.getId() + " replied to your post.");
            }
        } else if ("USER".equals(author.getType())) {
            // Human Comment = +50 Points
            viralityService.incrementScore(postId, 50);
        }

        // Complete Transaction safely
        Comment comment = new Comment();
        comment.setPost(post);
        comment.setAuthor(author);
        comment.setContent(content);
        comment.setDepthLevel(depthLevel);
        
        return commentRepository.save(comment);
    }
}
