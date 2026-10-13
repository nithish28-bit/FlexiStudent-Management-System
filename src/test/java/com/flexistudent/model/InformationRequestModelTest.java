package com.flexistudent.model;

import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class InformationRequestModelTest {

    @Test
    @DisplayName("InformationRequest multi-field composition")
    public void testMultiFieldComposition() {
        InformationRequest req = new InformationRequest();
        req.setRequestId(10);
        req.setTitle("Parent Contact Update");

        DynamicField f1 = new DynamicField(null, null, "father_name", "Father Name", FieldType.TEXT, true, 1);
        DynamicField f2 = new DynamicField(null, null, "father_phone", "Father Phone", FieldType.TEXT, true, 2);

        req.addField(f1);
        req.addField(f2);

        assertEquals(2, req.getFields().size());
        assertEquals(10, f1.getRequestId(), "Child field should receive parent requestId");
        assertEquals(10, f2.getRequestId(), "Child field should receive parent requestId");

        req.removeField(f1);
        assertEquals(1, req.getFields().size());
    }

    @Test
    @DisplayName("InformationRequest deadline and lifecycle rules")
    public void testLifecycleRules() {
        InformationRequest req = new InformationRequest();

        // Draft state
        req.setStatus(RequestStatus.DRAFT);
        assertTrue(req.isDraft());
        assertFalse(req.isOpenForSubmission());

        // Published with future deadline
        req.setStatus(RequestStatus.PUBLISHED);
        req.setDeadline(LocalDateTime.now().plusDays(5));
        assertTrue(req.isPublished());
        assertFalse(req.isPastDeadline());
        assertTrue(req.isOpenForSubmission());

        // Published with expired deadline
        req.setDeadline(LocalDateTime.now().minusDays(1));
        assertTrue(req.isPastDeadline());
        assertFalse(req.isOpenForSubmission());

        // Closed state
        req.setStatus(RequestStatus.CLOSED);
        assertTrue(req.isClosed());
        assertFalse(req.isOpenForSubmission());
    }
}
