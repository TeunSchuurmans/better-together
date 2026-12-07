package io.github.teunschuurmans.bettertogether.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * Collects log messages while a test runs, so a test can wait for the mod's own "Entered ...
 * mineshaft" lines and check that the mod's real detector reacted, not just its parsers.
 */
final class LogCapture extends AbstractAppender implements AutoCloseable {
  private final List<String> messages = new CopyOnWriteArrayList<>();
  private final LoggerContext context;

  private LogCapture(LoggerContext context) {
    super("bettertogether-gametest", null, null, true, Property.EMPTY_ARRAY);
    this.context = context;
  }

  static LogCapture attach() {
    LoggerContext context = (LoggerContext) LogManager.getContext(false);
    LogCapture capture = new LogCapture(context);
    capture.start();
    context.getConfiguration().getRootLogger().addAppender(capture, null, null);
    context.updateLoggers();
    return capture;
  }

  @Override
  public void append(LogEvent event) {
    messages.add(event.getMessage().getFormattedMessage());
  }

  /** Forgets everything captured so far, so a later wait only sees new messages. */
  void clear() {
    messages.clear();
  }

  /** True when a message equal to {@code text} was logged since the last {@link #clear()}. */
  boolean contains(String text) {
    return messages.contains(text);
  }

  /** True when a message containing {@code text} was logged since the last {@link #clear()}. */
  boolean anyContains(String text) {
    return messages.stream().anyMatch(message -> message.contains(text));
  }

  @Override
  public void close() {
    context.getConfiguration().getRootLogger().removeAppender(getName());
    context.updateLoggers();
    stop();
  }
}
