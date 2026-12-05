package com.gym.app.services;

import com.gym.app.domain.Member;
import com.gym.app.repository.MemberRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class MemberService {
    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = Objects.requireNonNull(
                memberRepository, "Member repository must not be null.");
    }

    public Member createMember(String fullName, String phone, String email)
            throws SQLException {
        return memberRepository.create(fullName, phone, email);
    }

    public List<Member> findAllMembers() throws SQLException {
        return memberRepository.findAll();
    }

    public Optional<Member> findMemberById(long memberId) throws SQLException {
        return memberRepository.findById(memberId);
    }

    public List<Member> searchMembers(String searchText) throws SQLException {
        return memberRepository.searchByText(searchText);
    }

    public int updateMemberProfile(Member member) throws SQLException {
        return memberRepository.updateProfile(member);
    }
}
