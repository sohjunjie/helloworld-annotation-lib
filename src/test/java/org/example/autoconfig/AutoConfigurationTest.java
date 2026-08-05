package org.example.autoconfig;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class AutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(SpringContextAutoConfiguration.class, AspectSetupAutoConfiguration.class);

    @Test
    @DisplayName("SpringContextAutoConfiguration registers in context")
    void testSpringContextAutoConfiguration() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(SpringContextAutoConfiguration.class);
            assertThat(context).hasSingleBean(AspectSetupAutoConfiguration.class);
        });
    }
}
