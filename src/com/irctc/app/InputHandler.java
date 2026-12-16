package com.irctc.app;

import java.util.Scanner;

/**
 * InputHandler manages safe console input via java.util.Scanner with validation.
 * Demonstrates Console Programming, Wrapper Parsing & Input Validation (Lectures 6-15).
 */
public class InputHandler {
    private Scanner scanner;

    public InputHandler() {
        this.scanner = new Scanner(System.in);
    }

    public String readString(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            System.out.println("\n>> [Input Stream Closed. Exiting.]");
            System.exit(0);
        }
        String line = scanner.nextLine();
        return line == null ? "" : line.trim();
    }
    public String readNonEmptyString(String prompt) {
        while (true) {
            String val = readString(prompt);
            if (val.length() > 0) {
                return val;
            }
            System.out.println(">> [Validation Error] This field cannot be left blank. Please enter again.");
        }
    }
    public int readInt(String prompt, int min, int max) {
        while (true) {
            String input = readString(prompt);
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println(String.format(">> [Validation Error] Please enter a number between %d and %d.", min, max));
            } catch (NumberFormatException nfe) {
                System.out.println(">> [Validation Error] Invalid integer format. Please enter numbers only.");
            }
        }
    }
    public double readDouble(String prompt, double min) {
        while (true) {
            String input = readString(prompt);
            try {
                double value = Double.parseDouble(input);
                if (value >= min) {
                    return value;
                }
                System.out.println(">> [Validation Error] Please enter a value >= " + min);
            } catch (NumberFormatException nfe) {
                System.out.println(">> [Validation Error] Invalid decimal number. Please enter numbers only.");
            }
        }
    }
    public boolean readYesNo(String prompt) {
        while (true) {
            String input = readString(prompt + " (Y/N): ");
            if (input.equalsIgnoreCase("Y") || input.equalsIgnoreCase("YES")) {
                return true;
            }
            if (input.equalsIgnoreCase("N") || input.equalsIgnoreCase("NO")) {
                return false;
            }
            System.out.println(">> [Validation Error] Please enter 'Y' for Yes or 'N' for No.");
        }
    }

    public void close() {
        if (scanner != null) {
            scanner.close();
        }
    }
}
