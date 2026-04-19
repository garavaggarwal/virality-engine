package com.virality.engine.controller;

import com.virality.engine.domain.Comment;
import com.virality.engine.domain.Post;
import com.virality.engine.dto.AddCommentRequest;
import com.virality.engine.dto.CreatePostRequest;
import com.virality.engine.dto.LikePostRequest;
import com.virality.engine.service.CommentService;
import com.virality.engine.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final CommentService commentService;

    @PostMapping
    public ResponseEntity<Post> createPost(@RequestBody CreatePostRequest request) {
        Post post = postService.createPost(request.getAuthorId(), request.getContent());
        return ResponseEntity.ok(post);
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<?> addComment(
            @PathVariable Long postId,
            @RequestBody AddCommentRequest request) {
        try {
            Comment comment = commentService.addComment(
                    postId, 
                    request.getAuthorId(), 
                    request.getContent(), 
                    request.getDepthLevel()
            );
            return ResponseEntity.ok(comment);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (RuntimeException e) {
            if (e.getMessage().contains("429")) {
                return ResponseEntity.status(429).body(e.getMessage());
            }
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<?> likePost(
            @PathVariable Long postId,
            @RequestBody LikePostRequest request) {
        try {
            postService.likePost(postId, request.getAuthorId());
            return ResponseEntity.ok("Post liked successfully");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
