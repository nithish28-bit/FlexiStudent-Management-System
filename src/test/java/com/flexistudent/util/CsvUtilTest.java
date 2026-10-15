package com.flexistudent.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying CsvUtil RFC 4180 compliance, formula injection defense,
 * and UTF-8 Unicode preservation.
 */
public class CsvUtilTest {

    @Test
    @DisplayName("Empty and null cells are formatted safely")
    public void testNullAndEmptyCell() {
        assertEquals("", CsvUtil.escapeCell(null));
        assertEquals("", CsvUtil.escapeCell(""));
        assertEquals("   ", CsvUtil.escapeCell("   "));
    }

    @Test
    @DisplayName("Normal plain text cells remain unquoted")
    public void testPlainText() {
        assertEquals("John Doe", CsvUtil.escapeCell("John Doe"));
        assertEquals("CSE", CsvUtil.escapeCell("CSE"));
        assertEquals("2026", CsvUtil.escapeCell("2026"));
    }

    @Test
    @DisplayName("RFC 4180: Cells with commas, quotes, and newlines are properly enclosed and escaped")
    public void testRfc4180SpecialCharacters() {
        // Commas
        assertEquals("\"Bangalore, India\"", CsvUtil.escapeCell("Bangalore, India"));

        // Quotes are escaped as double quotes
        assertEquals("\"He said \"\"Hello\"\"\"", CsvUtil.escapeCell("He said \"Hello\""));

        // Newlines
        assertEquals("\"Line 1\nLine 2\"", CsvUtil.escapeCell("Line 1\nLine 2"));
        assertEquals("\"Line 1\r\nLine 2\"", CsvUtil.escapeCell("Line 1\r\nLine 2"));

        // Mixed quotes and commas
        assertEquals("\"\"\"A, B\"\", C\"", CsvUtil.escapeCell("\"A, B\", C"));
    }

    @Test
    @DisplayName("Spreadsheet Formula Injection Defense: Cells starting with =, +, -, @, \\t, \\r are prefixed with apostrophe")
    public void testFormulaInjectionDefense() {
        // Starts with '='
        assertEquals("'=SUM(A1:A10)", CsvUtil.escapeCell("=SUM(A1:A10)"));
        assertEquals("'=cmd|' /C calc'!A0", CsvUtil.escapeCell("=cmd|' /C calc'!A0"));

        // Starts with '+'
        assertEquals("'+12345", CsvUtil.escapeCell("+12345"));

        // Starts with '-'
        assertEquals("'-5.5", CsvUtil.escapeCell("-5.5"));

        // Starts with '@'
        assertEquals("\"'@SUM(1,2)\"", CsvUtil.escapeCell("@SUM(1,2)"));
        assertEquals("'@username", CsvUtil.escapeCell("@username"));

        // Starts with Tab or Carriage return
        assertEquals("'\ttabbed", CsvUtil.escapeCell("\ttabbed"));
    }

    @Test
    @DisplayName("Formula injection defense combined with comma escaping")
    public void testFormulaInjectionWithComma() {
        // Starts with '=' and contains a comma -> prefix with ' and enclose in quotes
        String input = "=SUM(A1, B1)";
        String escaped = CsvUtil.escapeCell(input);
        assertEquals("\"'=SUM(A1, B1)\"", escaped);
    }

    @Test
    @DisplayName("writeCsv produces UTF-8 BOM, headers, and rows")
    public void testWriteCsvFullDocument() throws IOException {
        List<String> headers = List.of("Reg No", "Name", "Score", "Notes");
        List<List<String>> rows = List.of(
                List.of("21CS001", "Aarav Sharma", "8.95", "Clean record"),
                List.of("21CS002", "Ananya, R.", "-2", "=SUM(1, 2)"),
                List.of("21CS003", "José Müller", "9.1", "Schöne Grüße: தமிழ்")
        );

        StringWriter sw = new StringWriter();
        CsvUtil.writeCsv(headers, rows, sw);
        String csv = sw.toString();

        // Must start with UTF-8 BOM
        assertTrue(csv.startsWith("\uFEFF"));

        // Headers
        assertTrue(csv.contains("Reg No,Name,Score,Notes\r\n"));

        // Rows
        assertTrue(csv.contains("21CS001,Aarav Sharma,8.95,Clean record\r\n"));
        // Check escaping of comma, minus, formula
        assertTrue(csv.contains("\"Ananya, R.\""));
        assertTrue(csv.contains("'-2"));
        assertTrue(csv.contains("\"'=SUM(1, 2)\""));

        // Unicode preservation
        assertTrue(csv.contains("José Müller"));
        assertTrue(csv.contains("Schöne Grüße: தமிழ்"));
    }
}
