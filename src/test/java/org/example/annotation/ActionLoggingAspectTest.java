package org.example.annotation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ActionLoggingAspectTest {

    @Configuration
    @EnableAspectJAutoProxy
    static class TestConfig {
        @Bean
        public ActionLoggingAspect actionLoggingAspect() throws Exception {
            return new ActionLoggingAspect();
        }

        @Bean
        public DummyService dummyService() {
            return new DummyService();
        }
    }

    static class DummyService {

        @ActionLogging
        public String simpleMethod(String input) {
            return "Processed: " + input;
        }

        @ActionLogging(type = ActionLogging.LogType.BEFORE_ONLY)
        public String beforeOnlyMethod(String input) {
            return "BeforeOnly: " + input;
        }

        @ActionLogging(type = ActionLogging.LogType.AFTER_ONLY)
        public String afterOnlyMethod(String input) {
            return "AfterOnly: " + input;
        }

        @ActionLogging(excludeParamClass = {SecretData.class})
        public String methodWithExcludedParam(String normalParam, SecretData secretParam) {
            return normalParam;
        }

        @ActionLogging(constContext = {
                @ConstantContext(name = "module", value = "TEST_MODULE"),
                @ConstantContext(name = "env", value = "TEST_ENV")
        })
        public String methodWithConstContext(String input) {
            return "ConstContext: " + input;
        }

        @ActionLogging
        public String exceptionMethod() {
            throw new RuntimeException("Simulated failure");
        }

        @ActionLoggingList({
                @ActionLogging(type = ActionLogging.LogType.BEFORE_ONLY),
                @ActionLogging(type = ActionLogging.LogType.AFTER_ONLY)
        })
        public String multiAnnotationMethod(String input) {
            return "Multi: " + input;
        }

        @ActionLogging
        public Mono<String> monoMethod(String input) {
            return Mono.just("MonoProcessed: " + input);
        }

        @ActionLogging
        public Mono<String> monoExceptionMethod() {
            return Mono.error(new RuntimeException("Mono failure"));
        }
    }

    static class SecretData {
        private String secret = "12345";

        public String getSecret() {
            return secret;
        }
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    @Test
    @DisplayName("@ActionLogging intercepts simple synchronous method execution successfully")
    void testSimpleMethodExecution() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            String result = service.simpleMethod("hello");
            assertThat(result).isEqualTo("Processed: hello");
        });
    }

    @Test
    @DisplayName("@ActionLogging with BEFORE_ONLY type executes correctly")
    void testBeforeOnlyMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            String result = service.beforeOnlyMethod("test");
            assertThat(result).isEqualTo("BeforeOnly: test");
        });
    }

    @Test
    @DisplayName("@ActionLogging with AFTER_ONLY type executes correctly")
    void testAfterOnlyMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            String result = service.afterOnlyMethod("test");
            assertThat(result).isEqualTo("AfterOnly: test");
        });
    }

    @Test
    @DisplayName("@ActionLogging handles parameter exclusion")
    void testExcludedParamMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            String result = service.methodWithExcludedParam("normal", new SecretData());
            assertThat(result).isEqualTo("normal");
        });
    }

    @Test
    @DisplayName("@ActionLogging handles constant context")
    void testConstContextMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            String result = service.methodWithConstContext("data");
            assertThat(result).isEqualTo("ConstContext: data");
        });
    }

    @Test
    @DisplayName("@ActionLogging handles exception throwing and propagates exception")
    void testExceptionMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            assertThatThrownBy(service::exceptionMethod)
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("Simulated failure");
        });
    }

    @Test
    @DisplayName("@ActionLoggingList intercepts method with multiple annotations")
    void testMultiAnnotationMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            String result = service.multiAnnotationMethod("data");
            assertThat(result).isEqualTo("Multi: data");
        });
    }

    @Test
    @DisplayName("@ActionLogging handles Reactive Mono return type")
    void testMonoMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            Mono<String> monoResult = service.monoMethod("reactive");
            assertThat(monoResult.block()).isEqualTo("MonoProcessed: reactive");
        });
    }

    @Test
    @DisplayName("@ActionLogging handles Reactive Mono exception")
    void testMonoExceptionMethod() {
        contextRunner.run(context -> {
            DummyService service = context.getBean(DummyService.class);
            Mono<String> monoResult = service.monoExceptionMethod();
            assertThatThrownBy(monoResult::block)
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("Mono failure");
        });
    }
}
