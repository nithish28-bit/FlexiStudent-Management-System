package com.flexistudent.model;

import com.flexistudent.model.enums.FieldType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DynamicFieldModelTest {

    @Test
    @DisplayName("Select options JSON serialization and parsing")
    public void testSelectOptionsJson() {
        DynamicField field = new DynamicField();
        field.setFieldName("room_type");
        field.setFieldType(FieldType.SELECT);

        List<String> options = List.of("Single Occupancy", "Double Occupancy", "Triple Occupancy");
        field.setOptions(options);

        assertNotNull(field.getOptionsJson());
        assertTrue(field.getOptionsJson().contains("Single Occupancy"));

        List<String> parsed = field.getOptions();
        assertEquals(3, parsed.size());
        assertEquals("Single Occupancy", parsed.get(0));
    }

    @Test
    @DisplayName("Validation logic for required fields")
    public void testRequiredValidation() {
        DynamicField field = new DynamicField();
        field.setFieldLabel("Full Name");
        field.setRequired(true);

        assertNotNull(field.validateValue(null));
        assertNotNull(field.validateValue("   "));
        assertNull(field.validateValue("John Doe"));
    }

    @Test
    @DisplayName("Validation logic for typed fields: Number, Email, Select")
    public void testTypeValidation() {
        // Number validation
        DynamicField numField = new DynamicField();
        numField.setFieldName("age");
        numField.setFieldType(FieldType.NUMBER);
        numField.setRequired(false);

        assertNull(numField.validateValue("25"));
        assertNull(numField.validateValue("3.14"));
        assertNotNull(numField.validateValue("not_a_number"));

        // Email validation
        DynamicField emailField = new DynamicField();
        emailField.setFieldName("student_email");
        emailField.setFieldType(FieldType.EMAIL);
        emailField.setRequired(false);

        assertNull(emailField.validateValue("student@college.edu"));
        assertNotNull(emailField.validateValue("invalid-email"));

        // Select validation
        DynamicField selectField = new DynamicField();
        selectField.setFieldName("blood_group");
        selectField.setFieldType(FieldType.SELECT);
        selectField.setOptions(List.of("A+", "B+", "O+"));

        assertNull(selectField.validateValue("A+"));
        assertNotNull(selectField.validateValue("AB+"));
    }
}
