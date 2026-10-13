package com.flexistudent.model;

import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.model.enums.SubmissionStatus;
import com.flexistudent.model.enums.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EnumResolutionTest {

    @Test
    @DisplayName("UserRole case-insensitive parsing")
    public void testUserRole() {
        assertEquals(UserRole.ADMIN, UserRole.fromString("admin"));
        assertEquals(UserRole.ADMIN, UserRole.fromString("ADMIN"));
        assertEquals(UserRole.STUDENT, UserRole.fromString("Student"));
        assertNull(UserRole.fromString(null));
        assertThrows(IllegalArgumentException.class, () -> UserRole.fromString("UNKNOWN"));
    }

    @Test
    @DisplayName("FieldType resolution matching frontend types")
    public void testFieldType() {
        assertEquals(FieldType.TEXT, FieldType.fromString("text"));
        assertEquals(FieldType.TEXTAREA, FieldType.fromString("textarea"));
        assertEquals(FieldType.NUMBER, FieldType.fromString("number"));
        assertEquals(FieldType.EMAIL, FieldType.fromString("email"));
        assertEquals(FieldType.DATE, FieldType.fromString("date"));
        assertEquals(FieldType.URL, FieldType.fromString("url"));
        assertEquals(FieldType.SELECT, FieldType.fromString("select"));
    }

    @Test
    @DisplayName("RequestStatus and SubmissionStatus lifecycle values")
    public void testStatusEnums() {
        assertEquals(RequestStatus.DRAFT, RequestStatus.fromString("draft"));
        assertEquals(RequestStatus.PUBLISHED, RequestStatus.fromString("Published"));
        assertEquals(RequestStatus.CLOSED, RequestStatus.fromString("closed"));

        assertEquals(SubmissionStatus.PENDING, SubmissionStatus.fromString("pending"));
        assertEquals(SubmissionStatus.COMPLETED, SubmissionStatus.fromString("completed"));
        assertEquals(SubmissionStatus.OVERDUE, SubmissionStatus.fromString("overdue"));
    }
}
