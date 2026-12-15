package com.gym.app.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MemberContactDetailsDialogControllerTest {
    @Test
    void displayContactPreservesValuesAndLabelsMissingValues() {
        assertEquals("555-0101", MemberContactDetailsDialogController.displayContact("555-0101"));
        assertEquals("Not provided", MemberContactDetailsDialogController.displayContact(null));
        assertEquals("Not provided", MemberContactDetailsDialogController.displayContact(" "));
    }
}
