package com.gym.app.repository;

import com.gym.app.domain.Personnel;
import com.gym.app.domain.PersonnelDraft;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PersonnelRepository {
    Personnel create(PersonnelDraft draft) throws SQLException;

    List<Personnel> findAll() throws SQLException;

    Optional<Personnel> findById(long personnelId) throws SQLException;

    int update(Personnel personnel) throws SQLException;

    int deleteById(long personnelId) throws SQLException;
}
