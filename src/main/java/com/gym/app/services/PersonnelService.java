package com.gym.app.services;

import com.gym.app.domain.Personnel;
import com.gym.app.domain.PersonnelDraft;
import com.gym.app.repository.PersonnelRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class PersonnelService {
    private final PersonnelRepository personnelRepository;

    public PersonnelService(PersonnelRepository personnelRepository) {
        this.personnelRepository = Objects.requireNonNull(
                personnelRepository, "Personnel repository must not be null.");
    }

    public Personnel createPersonnel(PersonnelDraft draft) throws SQLException {
        return personnelRepository.create(draft);
    }

    public List<Personnel> findAllPersonnel() throws SQLException {
        return personnelRepository.findAll();
    }

    public Optional<Personnel> findPersonnelById(long personnelId) throws SQLException {
        return personnelRepository.findById(personnelId);
    }

    public int updatePersonnel(Personnel personnel) throws SQLException {
        return personnelRepository.update(personnel);
    }

    public int deletePersonnel(long personnelId) throws SQLException {
        return personnelRepository.deleteById(personnelId);
    }
}
