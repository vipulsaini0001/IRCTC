package com.irctc.utility;

import com.irctc.database.TrainDAO;
import com.irctc.model.Booking;
import com.irctc.model.Route;
import com.irctc.model.Station;
import com.irctc.model.Ticket;
import com.irctc.model.TrainSchedule;
import com.irctc.service.Train;
import com.irctc.service.TrainSearchManager;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StreamTokenizer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * FilePersistenceManager handles text, CSV, and byte-stream file operations with Collections.
 * Demonstrates:
 * 1. Byte streams: FileInputStream and FileOutputStream (Lectures 49-51)
 * 2. Character streams: FileReader, FileWriter, BufferedReader, BufferedWriter (Lectures 49-51)
 * 3. StreamTokenizer for structured token parsing into Station objects (Lectures 49-51)
 * 4. File Handling + Collections CSV import/export with validation & try-with-resources (Lectures 52-54).
 */
public class FilePersistenceManager {

    public static final String DEFAULT_EXPORT_DIR = "exports";

    private static void ensureParentDir(String filePath) {
        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    /**
     * Exports a ticket summary to a text file using FileWriter + BufferedWriter (Lectures 49-54).
     */
    public static boolean exportTicketToTextFile(Ticket ticket, String filePath) {
        if (ticket == null || filePath == null || filePath.trim().isEmpty()) {
            return false;
        }
        ensureParentDir(filePath);
        try (FileWriter fw = new FileWriter(filePath);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write("============================================================");
            bw.newLine();
            bw.write("IRCTC ELECTRONIC RESERVATION SLIP (EXPORTED RECEIPT)");
            bw.newLine();
            bw.write("PNR            : " + ticket.getPnr());
            bw.newLine();
            bw.write("Train Number   : " + ticket.getTrainNumber());
            bw.newLine();
            bw.write("Journey Date   : " + ticket.getJourneyDate());
            bw.newLine();
            bw.write("Ticket Type    : " + ticket.getTicketType());
            bw.newLine();
            bw.write("Status         : " + ticket.getBookingStatus());
            bw.newLine();
            bw.write(String.format("Total Fare     : Rs. %.2f", ticket.getTotalFare()));
            bw.newLine();
            bw.write("Passengers     : " + ticket.getPassengerList().size());
            bw.newLine();
            for (int i = 0; i < ticket.getPassengerList().size(); i++) {
                bw.write("  " + (i + 1) + ". " + ticket.getPassengerList().get(i).toString());
                bw.newLine();
            }
            bw.write("============================================================");
            bw.newLine();
            return true;
        } catch (IOException ioe) {
            System.out.println(">> [File Error] Failed to export ticket: " + ioe.getMessage());
            return false;
        }
    }

    /**
     * Copies a file using raw byte streams (FileInputStream & FileOutputStream) and returns bytes copied (Lectures 49-51).
     */
    public static long copyFileWithByteStreams(String sourcePath, String destinationPath) {
        if (sourcePath == null || destinationPath == null) {
            return -1;
        }
        ensureParentDir(destinationPath);
        long totalBytes = 0;
        byte[] buffer = new byte[1024];
        try (FileInputStream fis = new FileInputStream(sourcePath);
             FileOutputStream fos = new FileOutputStream(destinationPath)) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
            return totalBytes;
        } catch (IOException ioe) {
            System.out.println(">> [Byte Stream Error] " + ioe.getMessage());
            return -1;
        }
    }

    // ------------------------------------------------------------------
    // CSV support (RFC-4180 style): quoted fields, commas inside quotes,
    // escaped quotes ("" -> ") and line breaks inside quoted fields.
    // ------------------------------------------------------------------

    public static final int TRAIN_CSV_COLUMNS = 13;
    private static final String TRAIN_CSV_HEADER =
            "train_number,train_name,source,destination,distance_km,departure,arrival,duration_hrs,days,coaches,seats_per_coach,tatkal_pct,base_fare";
    private static final Pattern TIME_PATTERN = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    /** One parsed CSV record: its fields, the line it started on, and an error if it was malformed. */
    public static final class CsvRecord {
        private final int lineNumber;
        private final List<String> fields;
        private final String error; // null when the record is well-formed

        CsvRecord(int lineNumber, List<String> fields, String error) {
            this.lineNumber = lineNumber;
            this.fields = fields;
            this.error = error;
        }

        public int getLineNumber() {
            return lineNumber;
        }

        public List<String> getFields() {
            return fields;
        }

        public String getError() {
            return error;
        }

        public boolean isValid() {
            return error == null;
        }
    }

    /**
     * Escapes one value for CSV output: wraps it in quotes when it contains a comma, quote,
     * line break or leading/trailing space, and doubles any quote characters inside it.
     */
    public static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0
                || !value.equals(value.trim());
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    /** Joins already-typed values into one escaped CSV line (no trailing newline). */
    public static String toCsvLine(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(values[i]));
        }
        return sb.toString();
    }

    /** Parses CSV text into records. Malformed records are returned with an error message instead of aborting. */
    public static List<CsvRecord> parseCsv(String text) {
        List<CsvRecord> records = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return records;
        }
        if (text.charAt(0) == '﻿') {
            text = text.substring(1); // strip UTF-8 byte-order mark (e.g. files saved by Excel)
        }

        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldWasQuoted = false;
        boolean afterClosingQuote = false;
        String error = null;
        int line = 1;
        int recordStartLine = 1;
        int n = text.length();

        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < n && text.charAt(i + 1) == '"') {
                        field.append('"'); // escaped quote
                        i++;
                    } else {
                        inQuotes = false;
                        afterClosingQuote = true;
                    }
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    field.append(c);
                }
                continue;
            }

            if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
                fieldWasQuoted = false;
                afterClosingQuote = false;
            } else if (c == '\r' || c == '\n') {
                if (c == '\r' && i + 1 < n && text.charAt(i + 1) == '\n') {
                    i++;
                }
                fields.add(field.toString());
                records.add(new CsvRecord(recordStartLine, fields, error));
                fields = new ArrayList<>();
                field.setLength(0);
                fieldWasQuoted = false;
                afterClosingQuote = false;
                error = null;
                line++;
                recordStartLine = line;
            } else if (c == '"' && field.length() == 0 && !fieldWasQuoted) {
                inQuotes = true;
                fieldWasQuoted = true;
            } else if (afterClosingQuote) {
                if (error == null) {
                    error = "unexpected character after closing quote";
                }
                field.append(c);
            } else {
                field.append(c); // a quote in the middle of an unquoted field is kept as a literal character
            }
        }

        if (inQuotes) {
            error = "unterminated quoted field";
        }
        if (field.length() > 0 || !fields.isEmpty() || fieldWasQuoted) {
            fields.add(field.toString());
            records.add(new CsvRecord(recordStartLine, fields, error));
        }
        return records;
    }

    /**
     * Exports all trains from Collections to a CSV file using FileWriter (Lectures 52-54).
     * Values containing commas or quotes (for example "MON, WED, FRI") are quoted/escaped correctly.
     */
    public static boolean exportTrainsToCsv(List<Train> trains, String filePath) {
        if (trains == null || filePath == null || filePath.trim().isEmpty()) {
            return false;
        }
        ensureParentDir(filePath);
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(filePath), StandardCharsets.UTF_8)) {
            writer.write(TRAIN_CSV_HEADER);
            writer.newLine();
            for (Train t : trains) {
                Route r = t.getRoute();
                String line = toCsvLine(
                        t.getTrainNumber(),
                        t.getTrainName(),
                        r.getSourceStation(),
                        r.getDestinationStation(),
                        String.format(Locale.ROOT, "%.1f", r.getDistanceInKm()),
                        t.getSchedule().getDepartureTime(),
                        t.getSchedule().getArrivalTime(),
                        String.format(Locale.ROOT, "%.1f", t.getSchedule().getDurationHours()),
                        t.getSchedule().getOperatingDays(),
                        "3",
                        "6",
                        "25",
                        String.format(Locale.ROOT, "%.2f", t.getBaseFare()));
                writer.write(line);
                writer.newLine();
            }
            return true;
        } catch (IOException ioe) {
            System.out.println(">> [CSV Export Error] " + ioe.getMessage());
            return false;
        }
    }

    /**
     * Imports trains from a CSV file into TrainSearchManager and TrainDAO with validation (Lectures 52-54).
     * Handles quoted fields, commas inside quotes and escaped quotes. Bad rows are reported and skipped;
     * a missing or unreadable file is reported and returns 0. Returns the count of valid trains imported.
     */
    public static int importTrainsFromCsv(String filePath, TrainSearchManager tsm, TrainDAO trainDAO) {
        if (filePath == null || filePath.trim().isEmpty() || tsm == null) {
            return 0;
        }
        String content;
        try {
            content = new String(Files.readAllBytes(Paths.get(filePath.trim())), StandardCharsets.UTF_8);
        } catch (IOException | InvalidPathException e) {
            System.out.println(">> [CSV Import Error] Cannot read file '" + filePath + "': " + e.getMessage());
            return 0;
        }

        int importedCount = 0;
        for (CsvRecord rec : parseCsv(content)) {
            List<String> parts = rec.getFields();
            int lineNum = rec.getLineNumber();
            if (parts.size() == 1 && parts.get(0).trim().isEmpty()) {
                continue; // blank line
            }
            if (parts.get(0).trim().equals("train_number")) {
                continue; // header row
            }
            if (!rec.isValid()) {
                System.out.println(">> [CSV Validation] Skipping malformed line #" + lineNum + " (" + rec.getError() + ")");
                continue;
            }
            if (parts.size() != TRAIN_CSV_COLUMNS) {
                System.out.println(">> [CSV Validation] Skipping malformed line #" + lineNum + " (expected "
                        + TRAIN_CSV_COLUMNS + " columns, found " + parts.size() + ")");
                continue;
            }
            try {
                String num = parts.get(0).trim();
                String name = parts.get(1).trim().toUpperCase(Locale.ROOT);
                String src = parts.get(2).trim().toUpperCase(Locale.ROOT);
                String dest = parts.get(3).trim().toUpperCase(Locale.ROOT);
                double dist = Double.parseDouble(parts.get(4).trim());
                String dep = parts.get(5).trim();
                String arr = parts.get(6).trim();
                double duration = Double.parseDouble(parts.get(7).trim());
                String days = parts.get(8).trim().replace(";", ",");
                int coaches = Integer.parseInt(parts.get(9).trim());
                int seatsPerCoach = Integer.parseInt(parts.get(10).trim());
                int tatkalPct = Integer.parseInt(parts.get(11).trim());
                double baseFare = Double.parseDouble(parts.get(12).trim());

                String problem = validateTrainRow(num, name, src, dest, dist, dep, arr, duration, days,
                        coaches, seatsPerCoach, tatkalPct, baseFare);
                if (problem != null) {
                    System.out.println(">> [CSV Validation] Skipping invalid train data at line #" + lineNum + " (" + problem + ")");
                    continue;
                }

                Train train = new Train(num, name, new Route(src, dest, dist, new String[0]),
                        new TrainSchedule(dep, arr, duration, days), coaches, seatsPerCoach, tatkalPct, baseFare);
                tsm.addTrain(train);
                if (trainDAO != null) {
                    trainDAO.saveTrain(train);
                }
                importedCount++;
            } catch (NumberFormatException nfe) {
                System.out.println(">> [CSV Validation] Invalid numeric value at line #" + lineNum + ": " + nfe.getMessage());
            } catch (IllegalArgumentException iae) {
                System.out.println(">> [CSV Validation] Rejected train at line #" + lineNum + ": " + iae.getMessage());
            }
        }
        return importedCount;
    }

    /** Returns a short reason when a parsed train row is invalid, or null when it is acceptable. */
    private static String validateTrainRow(String num, String name, String src, String dest, double dist,
            String dep, String arr, double duration, String days, int coaches, int seatsPerCoach,
            int tatkalPct, double baseFare) {
        if (num.isEmpty() || name.isEmpty() || src.isEmpty() || dest.isEmpty()) {
            return "empty required field";
        }
        if (num.length() > 10 || src.length() > 10 || dest.length() > 10) {
            return "train number / station code longer than 10 characters";
        }
        if (Double.isNaN(dist) || Double.isInfinite(dist) || dist <= 0) {
            return "distance must be positive";
        }
        if (Double.isNaN(baseFare) || Double.isInfinite(baseFare) || baseFare <= 0) {
            return "fare must be positive";
        }
        if (Double.isNaN(duration) || Double.isInfinite(duration) || duration <= 0) {
            return "duration must be positive";
        }
        if (coaches <= 0 || seatsPerCoach <= 0) {
            return "coaches and seats per coach must be positive";
        }
        if (tatkalPct < 0 || tatkalPct > 100) {
            return "tatkal percentage must be between 0 and 100";
        }
        if (!TIME_PATTERN.matcher(dep).matches() || !TIME_PATTERN.matcher(arr).matches()) {
            return "time must be HH:mm";
        }
        if (days.isEmpty()) {
            return "operating days missing";
        }
        return null;
    }

    /**
     * Exports booking history records to CSV using FileWriter (Lectures 52-54).
     */
    public static boolean exportBookingsToCsv(List<Booking> bookings, String filePath) {
        if (bookings == null || filePath == null || filePath.trim().isEmpty()) {
            return false;
        }
        ensureParentDir(filePath);
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(filePath), StandardCharsets.UTF_8)) {
            writer.write("booking_id,pnr,user_id,train_number,booking_date,total_fare,payment_status,txn_ref");
            writer.newLine();
            for (Booking b : bookings) {
                writer.write(toCsvLine(
                        b.getBookingId(), b.getPnr(), b.getUserId(), b.getTrainNumber(),
                        b.getBookingDate(), String.format(Locale.ROOT, "%.2f", b.getTotalFare()),
                        b.getPaymentStatus(), b.getTransactionReference()));
                writer.newLine();
            }
            return true;
        } catch (IOException ioe) {
            System.out.println(">> [CSV Export Error] " + ioe.getMessage());
            return false;
        }
    }

    /**
     * Writes a sample station directory file for StreamTokenizer parsing (Lectures 49-51).
     */
    public static boolean writeSampleStationFile(String filePath) {
        ensureParentDir(filePath);
        try (FileWriter fw = new FileWriter(filePath);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write("NDLS New_Delhi 16\n");
            bw.write("MMCT Mumbai_Central 9\n");
            bw.write("BSB Varanasi_Junction 11\n");
            bw.write("BPL Bhopal_Junction 6\n");
            return true;
        } catch (IOException ioe) {
            System.out.println(">> [File Error] " + ioe.getMessage());
            return false;
        }
    }

    /**
     * Parses a station directory file using StreamTokenizer and FileReader into Station objects (Lectures 49-51).
     * Expected format per line: CODE NAME PLATFORMS (e.g., NDLS New_Delhi 16)
     */
    public static List<Station> parseStationsWithStreamTokenizer(String filePath) {
        List<Station> stations = new ArrayList<>();
        if (filePath == null) {
            return stations;
        }
        try (FileReader fr = new FileReader(filePath)) {
            StreamTokenizer tokenizer = new StreamTokenizer(fr);
            tokenizer.wordChars('_', '_');
            tokenizer.eolIsSignificant(false);

            while (tokenizer.nextToken() != StreamTokenizer.TT_EOF) {
                if (tokenizer.ttype == StreamTokenizer.TT_WORD) {
                    String code = tokenizer.sval;
                    if (tokenizer.nextToken() == StreamTokenizer.TT_WORD) {
                        String name = tokenizer.sval.replace('_', ' ');
                        if (tokenizer.nextToken() == StreamTokenizer.TT_NUMBER) {
                            int platforms = (int) tokenizer.nval;
                            stations.add(new Station(code, name, platforms));
                        }
                    }
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            // Multi-catch (Lectures 10-12): an unreadable file (IOException) and a
            // malformed station record rejected by the Station constructor
            // (IllegalArgumentException) are both treated as "parsing failed" here,
            // so one handler covers both without duplicating the log/return logic.
            System.out.println(">> [StreamTokenizer Error] " + e.getMessage());
        }
        return stations;
    }
}
