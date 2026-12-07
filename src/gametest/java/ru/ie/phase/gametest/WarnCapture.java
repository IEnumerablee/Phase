package ru.ie.phase.gametest;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.layout.PatternLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Перехват WARN/ERROR/FATAL на время одной синхронной операции
 * (например, {@code BlockEntity.load} с повреждённым NBT).
 *
 * <p>GameTest исполняет тесты батча в одном мире, но вызовы тестов идут
 * последовательно в серверном потоке, поэтому временный appender не
 * пересекается с другими сценариями. При невозможности установить
 * appender capture просто не собирает сообщения.</p>
 */
final class WarnCapture implements AutoCloseable {

    private final List<String> messages;
    private final Logger logger;
    private final Appender appender;

    private WarnCapture(List<String> messages, Logger logger, Appender appender) {
        this.messages = messages;
        this.logger = logger;
        this.appender = appender;
    }

    static WarnCapture start() {
        List<String> messages = new CopyOnWriteArrayList<>();
        org.apache.logging.log4j.Logger root = LogManager.getRootLogger();
        if (!(root instanceof Logger logger)) {
            return new WarnCapture(messages, null, null);
        }

        Appender appender = new Appender(messages);
        appender.start();
        logger.addAppender(appender);
        return new WarnCapture(messages, logger, appender);
    }

    List<String> messages() {
        return new ArrayList<>(messages);
    }

    @Override
    public void close() {
        if (logger != null && appender != null) {
            logger.removeAppender(appender);
            appender.stop();
        }
    }

    private static final class Appender extends AbstractAppender {

        private final List<String> messages;

        private Appender(List<String> messages) {
            super("phase-warn-capture", null, PatternLayout.createDefaultLayout(),
                    false, Property.EMPTY_ARRAY);
            this.messages = messages;
        }

        @Override
        public void append(LogEvent event) {
            // log4j: меньше intLevel — выше серьёзность.
            if (event.getLevel().intLevel() <= Level.WARN.intLevel()) {
                messages.add(event.getMessage().getFormattedMessage());
            }
        }
    }
}
