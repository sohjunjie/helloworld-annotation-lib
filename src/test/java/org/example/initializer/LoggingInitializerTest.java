package org.example.initializer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class LoggingInitializerTest {

    @AfterEach
    void tearDown() {
        System.clearProperty("spring.logging.utils");
    }

    @Test
    @DisplayName("Initializer works with default classpath configuration")
    void testInitializeDefault() {
        assertThatCode(() -> {
            LoggingInitializerContext context = LoggingInitializer.DEFAULT_INITIALIZER.initialize();
            assertThat(context).isNotNull();
            assertThat(context.getLoggingConfig()).isNotNull();
            assertThat(context.getActionLogger()).isNotNull();
        }).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Initializer handles missing config file gracefully without NPE")
    void testInitializeMissingConfig() {
        System.setProperty("spring.logging.utils", "non-existent-config-file.yml");
        assertThatCode(() -> {
            LoggingInitializerContext context = LoggingInitializer.DEFAULT_INITIALIZER.initialize();
            assertThat(context).isNotNull();
            assertThat(context.getLoggingConfig()).isNotNull();
            assertThat(context.getActionLogger()).isNotNull();
        }).doesNotThrowAnyException();
    }
}
