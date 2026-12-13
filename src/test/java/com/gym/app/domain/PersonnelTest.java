package com.gym.app.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gym.app.domain.Personnel.PersonnelStatus;
import com.gym.app.domain.Personnel.PersonnelType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PersonnelTest {
    @Test
    void normalizesOptionalPersonnelDetails() {
        PersonnelDraft draft = new PersonnelDraft(
                "  Alex Smith ",
                " 555-0100 ",
                " ",
                PersonnelType.STAFF,
                PersonnelStatus.ACTIVE,
                "  Morning  ",
                null);

        assertEquals("Alex Smith", draft.fullName());
        assertEquals("555-0100", draft.phone());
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
        assertThrows(IllegalArgumentException.class, () -> new Personnel(
                1, "Alex Smith", "555-0100", null,
                PersonnelType.STAFF, PersonnelStatus.ACTIVE, null, "Strength"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", " \t "})
    void rejectsMissingOrBlankFullName(String fullName) {
        assertThrows(IllegalArgumentException.class, () -> new PersonnelDraft(
                fullName, "555-0100", null,
                PersonnelType.STAFF, PersonnelStatus.ACTIVE, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Personnel(
                1, fullName, "555-0100", null,
                PersonnelType.STAFF, PersonnelStatus.ACTIVE, null, null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", " \t "})
    void rejectsMissingOrBlankPhone(String phone) {
        assertThrows(IllegalArgumentException.class, () -> new PersonnelDraft(
                "Alex Smith", phone, null,
                PersonnelType.STAFF, PersonnelStatus.ACTIVE, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Personnel(
                1, "Alex Smith", phone, null,
                PersonnelType.STAFF, PersonnelStatus.ACTIVE, null, null));
    }

    @Test
    void rejectsMissingPersonnelType() {
        assertThrows(NullPointerException.class, () -> new PersonnelDraft(
                "Alex Smith", "555-0100", null, null, PersonnelStatus.ACTIVE, null, null));
        assertThrows(NullPointerException.class, () -> new Personnel(
                1, "Alex Smith", "555-0100", null, null, PersonnelStatus.ACTIVE, null, null));
    }

    @Test
    void rejectsMissingPersonnelStatus() {
        assertThrows(NullPointerException.class, () -> new PersonnelDraft(
                "Alex Smith", "555-0100", null, PersonnelType.STAFF, null, null, null));
        assertThrows(NullPointerException.class, () -> new Personnel(
                1, "Alex Smith", "555-0100", null, PersonnelType.STAFF, null, null, null));
    }

    @Test
    void personalTrainerCannotHaveStaffShift() {
        assertThrows(IllegalArgumentException.class, () -> new PersonnelDraft(
                "Alex Smith", "555-0100", null,
                PersonnelType.PERSONAL_TRAINER, PersonnelStatus.ACTIVE, "Morning", null));
        assertThrows(IllegalArgumentException.class, () -> new Personnel(
                1, "Alex Smith", "555-0100", null,
                PersonnelType.PERSONAL_TRAINER, PersonnelStatus.ACTIVE, "Morning", null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", " \t "})
    void normalizesBlankOptionalFieldsForBothPersonnelTypes(String blank) {
        for (PersonnelType type : PersonnelType.values()) {
            PersonnelDraft draft = new PersonnelDraft(
                    "Alex Smith", "555-0100", blank, type, PersonnelStatus.ACTIVE, blank, blank);
            Personnel personnel = new Personnel(
                    1, "Alex Smith", "555-0100", blank, type, PersonnelStatus.ACTIVE, blank, blank);

            assertNull(draft.email());
            assertNull(draft.staffShift());
            assertNull(draft.trainerSpecialty());
            assertNull(personnel.email());
            assertNull(personnel.staffShift());
            assertNull(personnel.trainerSpecialty());
        }
    }

    @Test
    void trimsValidTrainerDetails() {
        PersonnelDraft draft = new PersonnelDraft(
                "  Alex Smith  ", "  555-0100  ", "  alex@example.test  ",
                PersonnelType.PERSONAL_TRAINER, PersonnelStatus.ACTIVE, " ", "  Strength  ");
        Personnel personnel = new Personnel(
                1, "  Alex Smith  ", "  555-0100  ", "  alex@example.test  ",
                PersonnelType.PERSONAL_TRAINER, PersonnelStatus.ACTIVE, " ", "  Strength  ");

        assertEquals("Alex Smith", personnel.fullName());
        assertEquals("555-0100", personnel.phone());
        assertEquals("alex@example.test", draft.email());
        assertEquals("alex@example.test", personnel.email());
        assertNull(draft.staffShift());
        assertNull(personnel.staffShift());
        assertEquals("Strength", draft.trainerSpecialty());
        assertEquals("Strength", personnel.trainerSpecialty());
    }
}
