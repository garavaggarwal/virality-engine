package com.virality.engine.dto;

import lombok.Data;

@Data
public class AddCommentRequest {
    private Long authorId;
    private String content;
    private Integer depthLevel;
}
