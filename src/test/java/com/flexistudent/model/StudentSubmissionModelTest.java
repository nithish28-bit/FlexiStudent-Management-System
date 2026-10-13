package com.flexistudent.model;

import com.flexistudent.model.enums.SubmissionStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class StudentSubmissionModelTest {

    @Test
    @DisplayName("StudentSubmission multi-answer composition and answersMap conversion")
    public void testAnswersComposition() {
        StudentSubmission sub = new StudentSubmission(1, 10, 2);

        SubmissionAnswer a1 = new SubmissionAnswer(1, 101, "Single Occupancy AC");
        a1.setFieldName("room_type");

        SubmissionAnswer a2 = new SubmissionAnswer(1, 102, "Vegetarian");
        a2.setFieldName("mess_type");

        sub.addAnswer(a1);
        sub.addAnswer(a2);

        assertEquals(2, sub.getAnswers().size());

        Map<String, String> map = sub.getAnswersMap();
        assertEquals(2, map.size());
        assertEquals("Single Occupancy AC", map.get("room_type"));
        assertEquals("Vegetarian", map.get("mess_type"));
    }

    @Test
    @DisplayName("Receipt ID generation and markCompleted lifecycle")
    public void testSubmissionLifecycle() {
        StudentSubmission sub = new StudentSubmission(2, 5, 3);
        assertTrue(sub.isPending());
        assertFalse(sub.isCompleted());
        assertNull(sub.getReceiptId());

        sub.markCompleted();

        assertTrue(sub.isCompleted());
        assertFalse(sub.isPending());
        assertNotNull(sub.getSubmittedAt());
        assertNotNull(sub.getReceiptId());
        assertTrue(sub.getReceiptId().startsWith("RCP-"));
    }
}
