package dev.deadsky.client;

/** Beta-Modus: wird vom Launcher nur fuer eingetragene Tester gesetzt (-Ddeadsky.beta=true). */
public final class Beta {
    private Beta() {}

    public static boolean enabled() {
        return "true".equals(System.getProperty("deadsky.beta"));
    }
}
