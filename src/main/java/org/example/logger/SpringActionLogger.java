package org.example.logger;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.annotation.ActionLogging;
import org.example.initializer.EnvironmentInitializerContext;
import org.example.initializer.LoggingFormat;
import org.example.util.MapperContextHelper;
import org.example.util.MapperQueryHelper;

import java.util.Map;
import java.util.Optional;

@Slf4j
public class SpringActionLogger implements ActionLogger {

    private final TypeReference<Map<String, Object>> mapTypeRef = new TypeReference<>() {};
    private final ObjectMapper mapper = new ObjectMapper()
            .setSerializationInclusion(JsonInclude.Include.NON_NULL)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private LoggingFormat defaultLoggingFormat;
    private Map<String, LoggingFormat> loggingFormats;
    private Map<String, Map<String, String>> lookupTables;
    private LoggingInterceptor interceptor;
    private Map<String, Object> loggingEnvironmentContextMap;

    private final static String LOGGING_ENVIRONMENT_FIELDNAME = "environment";

    public SpringActionLogger(LoggingFormat defaultLoggingFormat, Map<String, LoggingFormat> loggingFormats,
                              Map<String, Map<String, String>> lookupTables, LoggingInterceptor interceptor,
                              EnvironmentInitializerContext loggingEnvironmentContext) {
        this.defaultLoggingFormat = defaultLoggingFormat;
        this.loggingFormats = loggingFormats;
        this.lookupTables = lookupTables;
        this.interceptor = interceptor;
        this.loggingEnvironmentContextMap = mapper.convertValue(loggingEnvironmentContext, mapTypeRef);
    }

    @Override
    public String logBefore(String logFormatKey, Map<String, Object> context, ActionLogging.LogOption option) {
        LoggingFormat format = getLoggingFormat(logFormatKey);
        return generateLog(format.getBeforeFormat(), context, option);
    }
    @Override
    public String logAfter(String logFormatKey, Map<String, Object> context, ActionLogging.LogOption option) {
        LoggingFormat format = getLoggingFormat(logFormatKey);
        return generateLog(format.getAfterFormat(), context, option);
    }

    @Override
    public String logException(String logFormatKey, Map<String, Object> context, ActionLogging.LogOption option) {
        LoggingFormat format = getLoggingFormat(logFormatKey);
        return generateLog(format.getExceptionFormat(), context, option);
    }

    private String generateLog(Map<String, Object> logFormat, Map<String, Object> context, ActionLogging.LogOption option) {
        return Optional.ofNullable(logFormat)
                .filter(format -> !format.isEmpty())
                .map(format -> {
                    MapperContextHelper.setMapperContext(context, LOGGING_ENVIRONMENT_FIELDNAME, this.loggingEnvironmentContextMap);
                    Map<String, Object> logMessageMap = MapperQueryHelper.doMap(format, MapperQueryHelper.createMappingContext(context, lookupTables));
                    return writeAsJson(logMessageMap, option);
                })
                .orElse(null);
    }

    private String writeAsJson(Object obj, ActionLogging.LogOption option) {
        String messageWritten = null;
        try {
            switch (option) {
                case MASK -> messageWritten = interceptor.mask(mapper.writeValueAsString(obj));
                case ENCRYPT -> messageWritten = interceptor.encrypt(mapper.writeValueAsString(obj));
                default -> messageWritten = mapper.writeValueAsString(obj);
            }
        } catch (JsonProcessingException e) {
            log.warn("Failed to write log message");
        }
        log.info(messageWritten);
        return messageWritten;
    }

    private LoggingFormat getLoggingFormat(String logFormatKey) {
        return Optional.ofNullable(logFormatKey)
                .map(loggingFormats::get)
                .orElse(defaultLoggingFormat);
    }

}
