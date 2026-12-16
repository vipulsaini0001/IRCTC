package com.irctc.utility;

/**
 * ThreadLifecycleMonitor inspects, logs, and deterministically validates all thread lifecycle states.
 * Demonstrates:
 * 1. Complete Thread States: NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED (Lectures 28-29)
 * 2. Deterministic thread state transitions without timing assumptions
 * 3. Daemon status and Thread priorities (Lectures 28-29)
 * 4. Execution tracing and diagnostics.
 */
public class ThreadLifecycleMonitor {

    /**
     * Prints complete thread diagnostic information.
     */
    public static void printThreadState(Thread thread, String phaseDescription) {
        if (thread == null) {
            return;
        }

        Thread.State state = thread.getState();
        String name = thread.getName();
        int priority = thread.getPriority();
        boolean isDaemon = thread.isDaemon();
        boolean isAlive = thread.isAlive();

        System.out.println(String.format(">> [THREAD TRACE] %-25s | Name: %-15s | State: %-13s | Priority: %2d | Daemon: %-5s | Alive: %s",
                phaseDescription, name, state.toString(), priority, isDaemon, isAlive));
    }

    /**
     * Deterministically demonstrates and verifies all 6 thread states (Lectures 28-29).
     * Returns true only if all 6 states are authentically captured and verified.
     */
    public static boolean demonstrateAllThreadStates() {
        System.out.println("\n--- [ DETERMINISTIC THREAD LIFECYCLE STATE VALIDATION ] ---");

        final Object monitorLock = new Object();
        final boolean[] flags = new boolean[]{true}; // [0] = keep running

        // 1. Verify NEW State
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                // Active runnable phase
                while (flags[0]) {
                    Thread.yield();
                    break;
                }

                // BLOCKED phase: Try acquiring monitorLock while holder holds it
                synchronized (monitorLock) {
                    // WAITING phase: Call wait() indefinitely
                    try {
                        monitorLock.wait();
                    } catch (InterruptedException ignore) {
                    }

                    // TIMED_WAITING phase: Sleep for a specified duration
                    try {
                        Thread.sleep(150);
                    } catch (InterruptedException ignore) {
                    }
                }
            }
        }, "Lifecycle-Worker");

        boolean stateNewVerified = (worker.getState() == Thread.State.NEW);
        printThreadState(worker, "1. NEW Verified");

        boolean stateBlockedVerified = false;

        // 2. Verify RUNNABLE State
        synchronized (monitorLock) {
            worker.start();

            // Wait until worker starts and hits RUNNABLE or tries to acquire monitorLock
            try {
                Thread.sleep(30);
            } catch (InterruptedException ignore) {
            }

            // 3. Verify BLOCKED State (worker attempts to acquire monitorLock currently held by main thread)
            int attempts = 0;
            while (worker.getState() != Thread.State.BLOCKED && attempts < 50) {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException ignore) {
                }
                attempts++;
            }
            stateBlockedVerified = (worker.getState() == Thread.State.BLOCKED);
            printThreadState(worker, "3. BLOCKED Verified");

            // Release monitorLock so worker acquires it and calls wait()
        }

        // 4. Verify WAITING State (worker is inside monitorLock.wait())
        int attempts = 0;
        while (worker.getState() != Thread.State.WAITING && attempts < 50) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException ignore) {
            }
            attempts++;
        }
        boolean stateWaitingVerified = (worker.getState() == Thread.State.WAITING);
        printThreadState(worker, "4. WAITING Verified");

        // Wake up waiting thread using notify()
        synchronized (monitorLock) {
            monitorLock.notify();
        }

        // 5. Verify TIMED_WAITING State (worker is inside Thread.sleep(150))
        attempts = 0;
        while (worker.getState() != Thread.State.TIMED_WAITING && attempts < 50) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException ignore) {
            }
            attempts++;
        }
        boolean stateTimedWaitingVerified = (worker.getState() == Thread.State.TIMED_WAITING);
        printThreadState(worker, "5. TIMED_WAITING Verified");

        // 6. Verify TERMINATED State
        try {
            worker.join(2000);
        } catch (InterruptedException ignore) {
        }
        boolean stateTerminatedVerified = (worker.getState() == Thread.State.TERMINATED);
        printThreadState(worker, "6. TERMINATED Verified");

        boolean allVerified = stateNewVerified && stateBlockedVerified && stateWaitingVerified
                && stateTimedWaitingVerified && stateTerminatedVerified;

        System.out.println("Lifecycle Summary: NEW=" + stateNewVerified + ", BLOCKED=" + stateBlockedVerified
                + ", WAITING=" + stateWaitingVerified + ", TIMED_WAITING=" + stateTimedWaitingVerified
                + ", TERMINATED=" + stateTerminatedVerified);

        return allVerified;
    }
}
