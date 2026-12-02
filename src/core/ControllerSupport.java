package core;

import java.util.Locale;
import java.util.concurrent.Callable;

public final class ControllerSupport {
    private ControllerSupport() {
    }

    public static boolean isWindows() {
        return System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT).startsWith("windows");
    }

    public static <T> T initialize(Callable<T> initializer) {
        if (!isWindows()) {
            return null;
        }
        try {
            return initializer.call();
        } catch (Exception | LinkageError error) {
            System.err.println("XInput unavailable; using keyboard/mouse: " + error);
            return null;
        }
    }
}
