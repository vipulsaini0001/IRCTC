package com.irctc.app;

/**
 * Application entry point.
 */
public class Main {
    @SuppressWarnings("java:S1172") // "args" is required by the JVM main-method contract, even though unused here
    public static void main(String[] args) {
        Application app = new Application();
        app.start();
    }
}
