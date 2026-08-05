package org.example.initializer;

import brave.Tracer;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategy;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.StringSubstitutor;
import org.example.autoconfig.SpringContextAutoConfiguration;
import org.example.config.SpringLoggingConfig;
import org.example.loader.ClassPathResourceLoader;
import org.example.loader.ResourceLoader;
import org.example.logger.ActionLogger;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.example.LibConstant.*;

@Slf4j
public class LoggingInitializer {

    public static final LoggingInitializer DEFAULT_INITIALIZER = new LoggingInitializer();

    public LoggingInitializerContext initialize() throws IOException {
        ObjectMapper yamlObjectMapper = new ObjectMapper(new YAMLFactory())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .setPropertyNamingStrategy(PropertyNamingStrategy.KEBAB_CASE);

        ResourceLoader resourceLoader = new ClassPathResourceLoader();
        String configPath = getLoggingConfigFileClassPath();
        Resource r = resourceLoader.getResource(configPath);

        SpringLoggingConfig loggingConfig;
        if (r != null) {
            try (var inputStream = r.getInputStream()) {
                String loggingConfigString = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                loggingConfigString = StringSubstitutor.replace(loggingConfigString, System.getenv());
                loggingConfigString = StringSubstitutor.replace(loggingConfigString, System.getProperties());
                loggingConfig = yamlObjectMapper.readValue(loggingConfigString, SpringLoggingConfig.class);
            } catch (Exception e) {
                log.warn("Failed to load logging config file from classpath: {}. Using default configuration.", configPath, e);
                loggingConfig = new SpringLoggingConfig();
            }
        } else {
            log.info("Logging config file {} not found on classpath, using default configuration.", configPath);
            loggingConfig = new SpringLoggingConfig();
        }

        return new LoggingInitializerContext(
                loggingConfig,
                getSpringActionLogger(loggingConfig, resourceLoader),
                getTracer()
        );
    }

    private String getLoggingConfigFileClassPath() {
        String path;

        path = System.getenv(DEFAULT_LOGGING_CONFIG_ENVPARAM);
        if(path != null) return path;

        path = System.getProperty(DEFAULT_LOGGING_CONFIG_PROPPARAM);
        if(path != null) return path;

        return DEFAULT_LOGGING_CONFIG_CLASSPATH;
    }

    private ActionLogger getSpringActionLogger(SpringLoggingConfig loggingConfig, ResourceLoader resourceLoader) {
        return ActionLoggerInitializer
                .DEFAULT_INITIALIZER
                .initialize(loggingConfig, resourceLoader);
    }

    private Tracer getTracer() {
        return SpringContextAutoConfiguration.getBean(Tracer.class);
    }

}
