package com.gym.app.repository;

import com.gym.app.domain.Member;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface MemberRepository {
    Member create(String fullName, String phone, String email) throws SQLException;

    List<Member> findAll() throws SQLException;

    Optional<Member> findById(long memberId) throws SQLException;

    List<Member> searchByText(String searchText) throws SQLException;

    int updateProfile(Member member) throws SQLException;
}
