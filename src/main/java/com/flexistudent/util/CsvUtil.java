package com.flexistudent.util;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/**
 * Utility for formatting and escaping CSV documents in compliance with RFC 4180
 * and defending against spreadsheet formula injection (CSV injection).
 */
public final class CsvUtil {

    public static final String UTF8_BOM = "\uFEFF";

    private CsvUtil() {}

    /**
     * Sanitizes a cell value to prevent formula injection in spreadsheet viewers (Excel, Calc),
     * and escapes special characters (commas, double quotes, line breaks) according to RFC 4180.
     *
     * @param value raw cell string
     * @return escaped and sanitized CSV cell representation
     */
    public static String escapeCell(String value) {
        if (value == null) {
            return "";
        }

        String sanitized = value;

        // Defense against spreadsheet formula injection (OWASP guideline):
        // If cell begins with '=', '+', '-', '@', '\t', '\r', prefix with single quote "'"
        if (!sanitized.isEmpty()) {
            char firstChar = sanitized.charAt(0);
            if (firstChar == '=' || firstChar == '+' || firstChar == '-' || firstChar == '@'
                    || firstChar == '\t' || firstChar == '\r') {
                sanitized = "'" + sanitized;
            }
        }

        // RFC 4180: If cell contains comma, quote, newline, or carriage return,
        // enclose in quotes and escape internal quotes by doubling them.
        boolean needsQuotes = sanitized.contains(",") || sanitized.contains("\"")
                || sanitized.contains("\n") || sanitized.contains("\r");

        if (needsQuotes) {
            return "\"" + sanitized.replace("\"", "\"\"") + "\"";
        }

        return sanitized;
    }

    /**
     * Formats a row of cells into a single CSV line.
     *
     * @param cells list of cell values
     * @return comma-delimited row string
     */
    public static String formatRow(List<String> cells) {
        if (cells == null || cells.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(escapeCell(cells.get(i)));
        }
        return sb.toString();
    }

    /**
     * Writes an entire CSV document with UTF-8 BOM, headers, and rows to the given Writer.
     *
     * @param headers list of column headers
     * @param rows list of data rows
     * @param writer target writer
     * @throws IOException on write failure
     */
    public static void writeCsv(List<String> headers, List<List<String>> rows, Writer writer) throws IOException {
        writer.write(UTF8_BOM);

        if (headers != null && !headers.isEmpty()) {
            writer.write(formatRow(headers));
            writer.write("\r\n");
        }

        if (rows != null) {
            for (List<String> row : rows) {
                writer.write(formatRow(row));
                writer.write("\r\n");
            }
        }
        writer.flush();
    }
}
