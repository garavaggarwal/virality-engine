package com.virality.engine.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User extends Actor {

    private String username;
    
    private boolean isPremium;
    
    public User() {
        this.setType("USER");
    }
}
