package org.example.initializer;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.example.config.SpringLoggingConfig;
import org.example.loader.ResourceLoader;
import org.example.logger.ActionLogger;
import org.example.logger.LoggingInterceptor;
import org.example.logger.SpringActionLogger;
import org.example.logger.SpringLoggingInterceptor;
import org.example.util.MapperYamlCodec;
import org.springframework.core.io.Resource;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.example.LibConstant.*;

@Slf4j
public class ActionLoggerInitializer {

    public static final ActionLoggerInitializer DEFAULT_INITIALIZER = new ActionLoggerInitializer();

    public ActionLogger initialize(SpringLoggingConfig loggingConfig, ResourceLoader resourceLoader) {
        MapperYamlCodec yamlCodec = new MapperYamlCodec();

        LoggingFormat defaultLoggingFormat = getDefaultLoggingFormat(yamlCodec, resourceLoader);
        return new SpringActionLogger(
                defaultLoggingFormat,
                getLoggingFormats(loggingConfig, yamlCodec, resourceLoader, defaultLoggingFormat),
                getMapperLookupTables(loggingConfig, resourceLoader),
                getLoggingInterceptor(loggingConfig),
                getLoggingEnvironmentContext()
        );

    }

    private EnvironmentInitializerContext getLoggingEnvironmentContext() {
        return EnvironmentInitializer.DEFAULT_INITIALIZER.initialize();
    }

    private LoggingInterceptor getLoggingInterceptor(SpringLoggingConfig loggingConfig) {
        return new SpringLoggingInterceptor(loggingConfig.getEncryptKey(), loggingConfig.getEncryptPrefix(), loggingConfig.getEncryptSuffix(), loggingConfig.getMaskPatterns());
    }

    private Map<String, Map<String, String>> getMapperLookupTables(SpringLoggingConfig loggingConfig, ResourceLoader resourceLoader) {
        MapperYamlCodec yamlCodec = new MapperYamlCodec();
        String filepath = loggingConfig.getLookupFile();
        if(StringUtils.isBlank(filepath)) {
            return MapperYamlCodec.LookupTables.builder()
                    .tables(Collections.emptyMap())
                    .build().getTables();
        }

        Resource r = resourceLoader.getResource(filepath);
        if(r != null) {
            try {
                return yamlCodec.loadLookup(r.getInputStream()).getTables();
            } catch (FileNotFoundException e) {
                log.error("Unable to find lookup file {}", filepath);
            } catch (IOException e) {
                log.error("Unable to convert lookup file {}", filepath);
            }
        }

        return MapperYamlCodec.LookupTables.builder()
                .tables(Collections.emptyMap())
                .build().getTables();

    }

    private Map<String, LoggingFormat> getLoggingFormats(SpringLoggingConfig loggingConfig, MapperYamlCodec yamlCodec, ResourceLoader resourceLoader, LoggingFormat defaultLoggingFormat) {
        return loggingConfig.getLogFormat().entrySet().stream().collect(
                HashMap::new,
                (map, entry) -> {
                    Map<String, Object> before = initLogMessageFormatStructureMap(yamlCodec, entry.getValue().getBefore(), resourceLoader);
                    Map<String, Object> after = initLogMessageFormatStructureMap(yamlCodec, entry.getValue().getAfter(), resourceLoader);
                    Map<String, Object> exception = initLogMessageFormatStructureMap(yamlCodec, entry.getValue().getException(), resourceLoader);
                    map.put(entry.getKey(),
                            LoggingFormat.builder()
                                    .beforeFormat(before)
                                    .afterFormat(after)
                                    .exceptionFormat(exception)
                                    .build());
                },
                Map::putAll
        );
    }

    private LoggingFormat getDefaultLoggingFormat(MapperYamlCodec yamlCodec, ResourceLoader resourceLoader) {
        return LoggingFormat.builder()
                .beforeFormat(initLogMessageFormatStructureMap(yamlCodec, DEFAULT_BEFORE_LOGGING_FORMAT_CLASPATH, resourceLoader))
                .afterFormat(initLogMessageFormatStructureMap(yamlCodec, DEFAULT_AFTER_LOGGING_FORMAT_CLASPATH, resourceLoader))
                .exceptionFormat(initLogMessageFormatStructureMap(yamlCodec, DEFAULT_EXCEPTION_LOGGING_FORMAT_CLASPATH, resourceLoader))
                .build();
    }

    private Map<String, Object> initLogMessageFormatStructureMap(MapperYamlCodec yaml, String filepath, ResourceLoader resourceLoader) {
        Resource r = resourceLoader.getResource(filepath);
        if(r != null) {
            try {
                return yaml.loadMap(r.getInputStream());
            } catch (FileNotFoundException e) {
                log.error("Unable to find structure file {} ", filepath);
            } catch (IOException e) {
                log.error("Filed to convert structure file {}", filepath);
            }
        }
        return Collections.emptyMap();
    }

}
