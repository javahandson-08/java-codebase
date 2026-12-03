package com.example.library.member;

public record Member(long id, String name, String email, boolean active) {

    public Member deactivate() {
        return new Member(id, name, email, false);
    }
}
