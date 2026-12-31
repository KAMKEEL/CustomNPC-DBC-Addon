package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.npcdbcfixtures.Exit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Prints what a run is doing and ends one that stops getting on or keeps failing. It has a thread of its own, since a
 * game that waits for an answer runs no ticks. Also loads on a dedicated server.
 */
public final class Watchdog {
    static final int LAUNCH = 180, OPEN = 60, CONNECT = 90, STEP = 60;
    /** join, block or errors: fakes that case, to try the watchdog itself. */
    static final String FAKE = System.getProperty("npcdbc.fixtures.stall", "");
    private static final int MAX_ERRORS = 3;

    private static final long STARTED = System.currentTimeMillis();
    private static volatile long deadline;
    private static volatile String phase = "launch", run = "game";
    private static volatile int stepBudget = STEP;
    private static volatile List<String> report;
    static volatile Supplier<String> screen = () -> "none";

    private Watchdog() {
    }

    static void start() {
        alive(LAUNCH);
        say("watching");
        Thread thread = new Thread(Watchdog::watch, "Fixture watchdog");
        thread.setDaemon(true);
        thread.start();
    }

    /** The report that a stall is written into, and whose errors count. */
    static void watching(List<String> lines, String name, int secondsForAStep) {
        report = lines;
        run = name;
        stepBudget = secondsForAStep;
    }

    /** Something happened, and the next thing has this long. */
    static void progress(String what, int seconds) {
        phase = what;
        alive(seconds);
        say(what);
    }

    /** As {@link #progress}, for what happens every tick. */
    static void alive(int seconds) {
        deadline = System.currentTimeMillis() + seconds * 1000L;
    }

    /** Returns what {@link #stepDone} needs. */
    public static int stepStarted(String name) {
        progress(name + " start", stepBudget);
        return errors();
    }

    public static void stepDone(String name, int errorsBefore) {
        progress(name + (errors() > errorsBefore ? " failed" : " ok"), stepBudget);
    }

    /** The report is complete, so nothing may be written into it any more. */
    static void finished() {
        report = null;
        progress("finished", STEP);
    }

    static synchronized void end(String reason) {
        say("STALL " + reason + ", screen: " + screen.get());
        List<String> lines = report;
        if (lines != null) {
            lines.add("ERROR " + reason + ", screen: " + screen.get());
            FixtureMod.write(lines, run);
            report = null;
        }
        Thread.getAllStackTraces().forEach((thread, trace) -> {
            if (thread.getName().equals("Client thread") || thread.getName().equals("Server thread")) {
                System.out.println("[FIXTURE] " + thread.getName());
                for (StackTraceElement element : trace)
                    System.out.println("[FIXTURE]     at " + element);
            }
        });
        // Or a client would take this server for a running one
        FixtureMod.serverReady(false);
        System.out.flush();
        // The world is not saved: the tests only use copies.
        Exit.halt();
    }

    private static void say(String what) {
        System.out.println("[FIXTURE] " + run + " " + what + " +" + (System.currentTimeMillis() - STARTED) / 1000.0);
    }

    private static int errors() {
        List<String> lines = report;
        if (lines == null)
            return 0;
        synchronized (lines) {
            return (int) new ArrayList<>(lines).stream().filter(line -> line.startsWith("ERROR")).count();
        }
    }

    private static void watch() {
        // Twice in a row, so that a run that is about to finish its report still does
        boolean tooMany = false;
        while (true) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
            try {
                if (System.currentTimeMillis() > deadline)
                    end("stalled after: " + phase);
                boolean now = errors() >= MAX_ERRORS;
                if (tooMany && now)
                    end(MAX_ERRORS + " errors, stopping early");
                tooMany = now;
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
    }
}
