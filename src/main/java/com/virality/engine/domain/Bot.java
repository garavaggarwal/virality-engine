package com.virality.engine.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "bots")
@Getter
@Setter
public class Bot extends Actor {

    private String name;
    
    private String personaDescription;
    
    public Bot() {
        this.setType("BOT");
    }
}
