package com.gym.app.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gym.app.domain.Personnel.PersonnelStatus;
import com.gym.app.domain.Personnel.PersonnelType;
import org.junit.jupiter.api.Test;

class PersonnelTest {
    @Test
    void normalizesOptionalPersonnelDetails() {
        PersonnelDraft draft = new PersonnelDraft(
                "  Alex Smith ",
                " 555-0100 ",
                " ",
                PersonnelType.STAFF,
                PersonnelStatus.ACTIVE,
                "Morning",
                null);

        assertEquals("Alex Smith", draft.fullName());
        assertNull(draft.email());
        assertEquals("Morning", draft.staffShift());
    }

    @Test
    void staffCannotHaveTrainerSpecialty() {
        assertThrows(IllegalArgumentException.class, () -> new PersonnelDraft(
                "Alex Smith",
                "555-0100",
                null,
                PersonnelType.STAFF,
                PersonnelStatus.ACTIVE,
                null,
                "Strength"));
    }
}
