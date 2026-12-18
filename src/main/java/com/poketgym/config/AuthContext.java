package com.poketgym.config;

import com.poketgym.model.User;
import jakarta.enterprise.context.RequestScoped;

@RequestScoped
public class AuthContext {

    private User currentUser;
    private String rawToken;

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public String getRawToken() {
        return rawToken;
    }

    public void setRawToken(String rawToken) {
        this.rawToken = rawToken;
    }

    public String requireUserId() {
        if (currentUser == null) {
            throw new IllegalStateException("Authenticated user required");
        }
        return currentUser.id();
    }
}
