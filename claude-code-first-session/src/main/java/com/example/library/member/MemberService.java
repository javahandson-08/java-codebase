package com.example.library.member;

import java.util.Locale;

public class MemberService {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public Member register(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("A valid email is required");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (memberRepository.findByEmail(normalized).isPresent()) {
            throw new IllegalStateException("Email already registered: " + normalized);
        }
        return memberRepository.save(new Member(memberRepository.nextId(), name.trim(), normalized, true));
    }

    public Member deactivate(long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("No member with id " + memberId));
        return memberRepository.save(member.deactivate());
    }
}
