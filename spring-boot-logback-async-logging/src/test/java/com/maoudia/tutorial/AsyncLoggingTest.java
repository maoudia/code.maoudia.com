package com.maoudia.tutorial;

import ch.qos.logback.classic.AsyncAppender;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.AppenderBase;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
class AsyncLoggingTest {

    @Value("${logging.file.name}")
    private Path logFile;

    @Test
    void rootLoggerOnlyUsesAsyncAppenders() {
        Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);

        assertThat(root.getAppender("ASYNC_CONSOLE")).isInstanceOf(AsyncAppender.class);
        assertThat(root.getAppender("ASYNC_FILE")).isInstanceOf(AsyncAppender.class);
        assertThat(root.getAppender("CONSOLE")).isNull();
        assertThat(root.getAppender("FILE")).isNull();
    }

    @Test
    void eventsReachTheFile() {
        String message = "async event " + System.nanoTime();

        LoggerFactory.getLogger(getClass()).info(message);

        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(Files.readString(logFile)).contains(message));
    }

    @Test
    void infoIsDroppedAndWarnIsKeptWhenTheQueueIsNearlyFull() throws InterruptedException {
        SlowAppender slow = new SlowAppender();
        AsyncAppender async = new AsyncAppender();
        LoggerContext context = new LoggerContext();
        context.setMDCAdapter(new LogbackMDCAdapter());
        Logger logger = context.getLogger("test");
        slow.setContext(context);
        slow.start();
        async.setContext(context);
        async.setQueueSize(10);
        async.addAppender(slow);
        async.start();
        logger.addAppender(async);

        logger.info("taken by the worker");
        assertThat(slow.busy.await(5, TimeUnit.SECONDS)).isTrue();
        for (int i = 0; i < 20; i++) {
            logger.info("info {}", i);
        }
        logger.warn("still accepted");
        slow.release.countDown();
        async.stop();

        // 10 slots, and INFO is refused once fewer than 10 / 5 = 2 are free.
        assertThat(slow.events).filteredOn(event -> event.getLevel() == Level.INFO).hasSize(10);
        assertThat(slow.events).extracting(ILoggingEvent::getFormattedMessage).endsWith("still accepted");
    }

    private static class SlowAppender extends AppenderBase<ILoggingEvent> {
        final CountDownLatch busy = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final List<ILoggingEvent> events = new CopyOnWriteArrayList<>();

        @Override
        protected void append(ILoggingEvent event) {
            busy.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            events.add(event);
        }
    }
}
