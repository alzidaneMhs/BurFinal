package io.github.azenenen.burfinal;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.ILoggerFactory;
import org.slf4j.IMarkerFactory;
import org.slf4j.Logger;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.helpers.BasicMarkerFactory;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.helpers.MessageFormatter;
import org.slf4j.helpers.NOPMDCAdapter;
import org.slf4j.spi.MDCAdapter;
import org.slf4j.spi.SLF4JServiceProvider;

/** Keeps what is logged during a test, so that errors that were only written down are noticed. */
public final class Logs implements SLF4JServiceProvider {

    public record Line(Level level, String text, Throwable cause) {
        @Override
        public String toString() {
            var all = new StringBuilder(level + " " + text);
            for (var one = cause; one != null; one = one.getCause()) {
                all.append("\n  ").append(one);
                for (int i = 0; i < Math.min(8, one.getStackTrace().length); i++) {
                    all.append("\n    at ").append(one.getStackTrace()[i]);
                }
            }
            return all.toString();
        }
    }

    /** Tests in one process run one after another. */
    public static final List<Line> LINES = new CopyOnWriteArrayList<>();

    /** For problems that a test wanted to have. */
    public static void forget() {
        LINES.clear();
    }

    private static final class Recorder extends LegacyAbstractLogger {
        private static final long serialVersionUID = 1;

        Recorder(String name) {
            this.name = name;
        }

        @Override
        protected String getFullyQualifiedCallerName() {
            return null;
        }

        @Override
        protected void handleNormalizedLoggingCall(Level level, Marker marker, String message, Object[] arguments, Throwable throwable) {
            var text = MessageFormatter.basicArrayFormat(message, arguments);
            LINES.add(new Line(level, text, throwable));
            System.out.println(LINES.getLast());
        }

        @Override
        public boolean isTraceEnabled() {
            return false;
        }

        @Override
        public boolean isDebugEnabled() {
            return false;
        }

        @Override
        public boolean isInfoEnabled() {
            return true;
        }

        @Override
        public boolean isWarnEnabled() {
            return true;
        }

        @Override
        public boolean isErrorEnabled() {
            return true;
        }
    }

    private final ILoggerFactory factory = Recorder::new;
    private final IMarkerFactory markers = new BasicMarkerFactory();

    @Override
    public ILoggerFactory getLoggerFactory() {
        return factory;
    }

    @Override
    public IMarkerFactory getMarkerFactory() {
        return markers;
    }

    @Override
    public MDCAdapter getMDCAdapter() {
        return new NOPMDCAdapter();
    }

    @Override
    public String getRequestedApiVersion() {
        return "2.0.99";
    }

    @Override
    public void initialize() {}
}
