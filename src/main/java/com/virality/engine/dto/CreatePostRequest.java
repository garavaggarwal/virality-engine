package com.virality.engine.dto;

import lombok.Data;

@Data
public class CreatePostRequest {
    private Long authorId;
    private String content;
}
