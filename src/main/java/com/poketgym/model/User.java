package com.poketgym.model;

public record User(
        String id,
        String email,
        String passwordHash,
        String handle,
        String roleClass,
        String district,
        int streetCred,
        int xp,
        String createdAt
) {
    public UserView toView() {
        return new UserView(id, email, handle, roleClass, district, streetCred, xp, createdAt);
    }

    public record UserView(
            String id,
            String email,
            String handle,
            String roleClass,
            String district,
            int streetCred,
            int xp,
            String createdAt
    ) {}
}
