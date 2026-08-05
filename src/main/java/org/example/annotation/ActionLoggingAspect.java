package org.example.annotation;

import brave.Span;
import brave.Tracer;
import brave.propagation.TraceContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.example.config.SpringLoggingConfig;
import org.example.initializer.LoggingInitializer;
import org.example.initializer.LoggingInitializerContext;
import org.example.logger.ActionLogger;
import org.example.util.MapperContextHelper;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.example.LibConstant.*;

@Slf4j
@Aspect
public class ActionLoggingAspect {

    private final ObjectMapper mapper = new ObjectMapper();
    private final TypeReference<Map<String, Object>> mapTypeRef = new TypeReference<>() {};
    private final ActionLogger actionLogger;
    private final Tracer tracer;

    private final Set<String> supportedLoggingFormat;

    private final String LOGGING_CONTEXT_NAME = "spring-logging";
    private final String LOGGING_PARAM_FIELDNAME = "param";
    private final String LOGGING_STARTTIME_FIELDNAME = "startTime";
    private final String LOGGING_ENDTIME_FIELDNAME = "endTime";
    private final String LOGGING_TIMETAKEN_FIELDNAME = "timeTaken";
    private final String LOGGING_TRACEID_FIELDNAME = "traceId";
    private final String LOGGING_SPANID_FIELDNAME = "spanId";
    private final String LOGGING_SERVICEFULLMETHODNAME_FIELDNAME = "serviceFullMethodName";

    private final String LOGGING_RESPONSE_FIELDNAME = "response";
    private final String LOGGING_EXCEPTIONMESSAGE_FIELDNAME = "exceptionMessage";
    private final String LOGGING_EXCEPTIONSTACKTRACE_FIELDNAME = "exceptionStackTrace";

    public ActionLoggingAspect() throws IOException {
        LoggingInitializerContext initializerContext = LoggingInitializer.DEFAULT_INITIALIZER.initialize();

        actionLogger = initializerContext.getActionLogger();
        tracer = initializerContext.getTracer();

        SpringLoggingConfig loggingConfig = initializerContext.getLoggingConfig();
        supportedLoggingFormat = loggingConfig.getLogFormat().keySet();
    }

    @Around("@annotation(annotation)")
    public Object doActionLoggingAdvice(ProceedingJoinPoint jp, ActionLogging annotation) throws Throwable {

        MethodSignature methodSignature = (MethodSignature) jp.getSignature();
        String serviceMethodSignature = methodSignature.getDeclaringTypeName() + "." + methodSignature.getName();
        List<String> serviceParameterClassNames = Arrays.stream(methodSignature.getParameterTypes())
                .map(Class::getCanonicalName)
                .toList();

        Iterator<ActionLogging> actionLoggingIterator = Collections.singletonList(annotation).iterator();
        Class returnType = methodSignature.getReturnType();

        if(tracer == null) {
            return handleActionLogger(returnType, actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
        }

        return handleActionLoggerWithTracer(returnType, actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
    }

    @Around("@annotation(annotation)")
    public Object doActionLoggingListAdvice(ProceedingJoinPoint jp, ActionLoggingList annotation) throws Throwable {

        MethodSignature methodSignature = (MethodSignature) jp.getSignature();
        String serviceMethodSignature = methodSignature.getDeclaringTypeName() + "." + methodSignature.getName();
        List<String> serviceParameterClassNames = Arrays.stream(methodSignature.getParameterTypes())
                .map(Class::getCanonicalName)
                .toList();

        Iterator<ActionLogging> actionLoggingIterator = Arrays.asList(annotation.value()).iterator();
        Class returnType = methodSignature.getReturnType();

        if(tracer == null) {
            return handleActionLogger(returnType, actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
        }

        return handleActionLoggerWithTracer(returnType, actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
    }

    private Object handleActionLogger(Class returnType, Iterator<ActionLogging> actionLoggingIterator, ProceedingJoinPoint jp, String serviceMethodSignature, List<String> serviceParameterClassNames) throws Throwable {
        if(Mono.class == returnType) {
            return handleMonoActionLogger(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
        }
        return handleActionLogger(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
    }

    private Object handleActionLoggerWithTracer(Class returnType, Iterator<ActionLogging> actionLoggingIterator, ProceedingJoinPoint jp, String serviceMethodSignature, List<String> serviceParameterClassNames) throws Throwable {
        if(Mono.class == returnType) {
            return handleMonoActionLoggerWithTracer(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
        }
        return handleActionLoggerWithTracer(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);
    }

    private Object handleActionLogger(Iterator<ActionLogging> actionLoggingIterator, ProceedingJoinPoint jp, String serviceMethodSignature, List<String> serviceParameterClassNames) throws Throwable {
        if(!actionLoggingIterator.hasNext()) {
            return jp.proceed();
        }

        ActionLogging logger = actionLoggingIterator.next();
        String logFormatKey = getSupportedLoggingFormat(logger.format(), serviceMethodSignature);

        Map<String, Object> loggingContext = buildLoggingContext(logger, jp);

        Map<String, Object> subLoggingContext = new HashMap<>();
        Long startTime = System.currentTimeMillis();
        Long endTime;
        Long timeTaken;

        try {

            subLoggingContext.put(LOGGING_STARTTIME_FIELDNAME, startTime);
            subLoggingContext.put(LOGGING_SERVICEFULLMETHODNAME_FIELDNAME, serviceMethodSignature);
            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);

            doActionLoggingBefore(logFormatKey, loggingContext, logger.type(), logger.option());
            Object result = handleActionLogger(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);

            endTime = System.currentTimeMillis();
            timeTaken = endTime - startTime;

            subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
            subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
            loggingContext.putAll(mapper.convertValue(Collections.singletonMap(LOGGING_RESPONSE_FIELDNAME, result), mapTypeRef));

            doActionLoggingAfter(logFormatKey, loggingContext, logger.type(), logger.option());
            return result;

        } catch (Throwable throwable) {
            endTime = System.currentTimeMillis();
            timeTaken = endTime - startTime;

            subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
            subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
            loggingContext.put(LOGGING_EXCEPTIONMESSAGE_FIELDNAME, throwable.toString());
            loggingContext.put(LOGGING_EXCEPTIONSTACKTRACE_FIELDNAME, Arrays.stream(throwable.getStackTrace())
                    .map(Object::toString)
                    .collect(Collectors.toList()));

            doActionLoggingException(logFormatKey, loggingContext, logger.type(), logger.option());
            throw throwable;
        }

    }

    private Object handleActionLoggerWithTracer(Iterator<ActionLogging> actionLoggingIterator, ProceedingJoinPoint jp, String serviceMethodSignature, List<String> serviceParameterClassNames) throws Throwable {
        if(!actionLoggingIterator.hasNext()) {
            return jp.proceed();
        }

        ActionLogging logger = actionLoggingIterator.next();
        String logFormatKey = getSupportedLoggingFormat(logger.format(), serviceMethodSignature);

        Map<String, Object> loggingContext = buildLoggingContext(logger, jp);

        Map<String, Object> subLoggingContext = new HashMap<>();
        Long startTime = System.currentTimeMillis();
        Long endTime;
        Long timeTaken;

        Span newSpan = this.tracer.nextSpan().name(serviceMethodSignature);
        try(Tracer.SpanInScope ws = this.tracer.withSpanInScope(newSpan.start())) {
            try {

                subLoggingContext.put(LOGGING_STARTTIME_FIELDNAME, startTime);
                subLoggingContext.put(LOGGING_SERVICEFULLMETHODNAME_FIELDNAME, serviceMethodSignature);
                subLoggingContext.put(LOGGING_TRACEID_FIELDNAME, getSpanTraceId(newSpan));
                subLoggingContext.put(LOGGING_SPANID_FIELDNAME, getSpanSpanId(newSpan));
                MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);

                doActionLoggingBefore(logFormatKey, loggingContext, logger.type(), logger.option());
                Object result = handleActionLogger(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames);

                endTime = System.currentTimeMillis();
                timeTaken = endTime - startTime;

                subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
                subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
                MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
                loggingContext.putAll(mapper.convertValue(Collections.singletonMap(LOGGING_RESPONSE_FIELDNAME, result), mapTypeRef));

                doActionLoggingAfter(logFormatKey, loggingContext, logger.type(), logger.option());
                return result;

            } catch (Throwable throwable) {
                endTime = System.currentTimeMillis();
                timeTaken = endTime - startTime;

                subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
                subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
                MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
                loggingContext.put(LOGGING_EXCEPTIONMESSAGE_FIELDNAME, throwable.toString());
                loggingContext.put(LOGGING_EXCEPTIONSTACKTRACE_FIELDNAME, Arrays.stream(throwable.getStackTrace())
                        .map(Object::toString)
                        .collect(Collectors.toList()));

                doActionLoggingException(logFormatKey, loggingContext, logger.type(), logger.option());
                throw throwable;
            }
        } finally {
            newSpan.finish();
        }

    }

    private Mono<Object> handleMonoActionLogger(Iterator<ActionLogging> actionLoggingIterator, ProceedingJoinPoint jp, String serviceMethodSignature, List<String> serviceParameterClassNames) throws Throwable {
        if(!actionLoggingIterator.hasNext()) {
            return (Mono<Object>) jp.proceed();
        }
        ActionLogging logger = actionLoggingIterator.next();
        String logFormatKey = getSupportedLoggingFormat(logger.format(), serviceMethodSignature);
        return Mono.defer(() -> {
            Map<String, Object> loggingContext = buildLoggingContext(logger, jp);

            Map<String, Object> subLoggingContext = new HashMap<>();
            Long startTime = System.currentTimeMillis();

            subLoggingContext.put(LOGGING_STARTTIME_FIELDNAME, startTime);
            subLoggingContext.put(LOGGING_SERVICEFULLMETHODNAME_FIELDNAME, serviceMethodSignature);
            subLoggingContext.put(LOGGING_SERVICEFULLMETHODNAME_FIELDNAME, serviceMethodSignature);
            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);

            try {
                return handleMonoActionLogger(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames)
                        .doOnSubscribe(subscription -> {
                            doActionLoggingBefore(logFormatKey, loggingContext, logger.type(), logger.option());
                        })
                        .doOnSuccess(obj -> {
                            Long endTime = System.currentTimeMillis();
                            Long timeTaken = endTime - startTime;
                            subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
                            subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
                            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
                            loggingContext.putAll(mapper.convertValue(Collections.singletonMap(LOGGING_RESPONSE_FIELDNAME, obj), mapTypeRef));
                            doActionLoggingAfter(logFormatKey, loggingContext, logger.type(), logger.option());
                        })
                        .doOnError(err -> {
                            Long endTime = System.currentTimeMillis();
                            Long timeTaken = endTime - startTime;
                            subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
                            subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
                            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
                            loggingContext.put(LOGGING_EXCEPTIONMESSAGE_FIELDNAME, err.toString());
                            loggingContext.put(LOGGING_EXCEPTIONSTACKTRACE_FIELDNAME, Arrays.stream(err.getStackTrace())
                                    .map(Object::toString)
                                    .collect(Collectors.toList()));
                            doActionLoggingException(logFormatKey, loggingContext, logger.type(), logger.option());
                        });
            } catch (Throwable throwable) {
                return Mono.error(throwable);
            }
        });
    }

    private Mono<Object> handleMonoActionLoggerWithTracer(Iterator<ActionLogging> actionLoggingIterator, ProceedingJoinPoint jp, String serviceMethodSignature, List<String> serviceParameterClassNames) throws Throwable {
        if(!actionLoggingIterator.hasNext()) {
            return (Mono<Object>) jp.proceed();
        }
        ActionLogging logger = actionLoggingIterator.next();
        String logFormatKey = getSupportedLoggingFormat(logger.format(), serviceMethodSignature);
        return Mono.defer(() -> {
            Map<String, Object> loggingContext = buildLoggingContext(logger, jp);

            Map<String, Object> subLoggingContext = new HashMap<>();
            Long startTime = System.currentTimeMillis();

            Span newSpan = this.tracer.nextSpan().name(serviceMethodSignature);

            subLoggingContext.put(LOGGING_STARTTIME_FIELDNAME, startTime);
            subLoggingContext.put(LOGGING_SERVICEFULLMETHODNAME_FIELDNAME, serviceMethodSignature);
            subLoggingContext.put(LOGGING_TRACEID_FIELDNAME, getSpanTraceId(newSpan));
            subLoggingContext.put(LOGGING_SPANID_FIELDNAME, getSpanSpanId(newSpan));
            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);

            try {
                return handleMonoActionLogger(actionLoggingIterator, jp, serviceMethodSignature, serviceParameterClassNames)
                        .doOnSubscribe(subscription -> {
                            newSpan.start();
                            doActionLoggingBeforeWithSpan(newSpan, logFormatKey, loggingContext, logger.type(), logger.option());
                        })
                        .doOnSuccess(obj -> {
                            Long endTime = System.currentTimeMillis();
                            Long timeTaken = endTime - startTime;
                            subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
                            subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
                            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
                            loggingContext.putAll(mapper.convertValue(Collections.singletonMap(LOGGING_RESPONSE_FIELDNAME, obj), mapTypeRef));
                            doActionLoggingAfterWithSpan(newSpan, logFormatKey, loggingContext, logger.type(), logger.option());
                        })
                        .doOnError(err -> {
                            Long endTime = System.currentTimeMillis();
                            Long timeTaken = endTime - startTime;
                            subLoggingContext.put(LOGGING_ENDTIME_FIELDNAME, endTime);
                            subLoggingContext.put(LOGGING_TIMETAKEN_FIELDNAME, timeTaken);
                            MapperContextHelper.setMapperContext(loggingContext, LOGGING_CONTEXT_NAME, subLoggingContext);
                            loggingContext.put(LOGGING_EXCEPTIONMESSAGE_FIELDNAME, err.toString());
                            loggingContext.put(LOGGING_EXCEPTIONSTACKTRACE_FIELDNAME, Arrays.stream(err.getStackTrace())
                                    .map(Object::toString)
                                    .collect(Collectors.toList()));
                            doActionLoggingExceptionWithSpan(newSpan, logFormatKey, loggingContext, logger.type(), logger.option());
                        })
                        .doFinally(s -> {
                            newSpan.finish();
                        });
            } catch (Throwable throwable) {
                return Mono.error(throwable);
            }
        });
    }

    private void doActionLoggingBefore(String logFormatKey, Map<String, Object> loggingContext, ActionLogging.LogType logType, ActionLogging.LogOption option) {
        switch (logType) {
            case BEFORE_AFTER, BEFORE_ONLY -> actionLogger.logBefore(logFormatKey, loggingContext, option);
        }
    }

    private void doActionLoggingAfter(String logFormatKey, Map<String, Object> loggingContext, ActionLogging.LogType logType, ActionLogging.LogOption option) {
        switch (logType) {
            case BEFORE_AFTER, AFTER_ONLY -> actionLogger.logAfter(logFormatKey, loggingContext, option);
        }
    }

    private void doActionLoggingException(String logFormatKey, Map<String, Object> loggingContext, ActionLogging.LogType logType, ActionLogging.LogOption option) {
        switch (logType) {
            case BEFORE_AFTER, AFTER_ONLY -> actionLogger.logException(logFormatKey, loggingContext, option);
        }
    }

    private void doActionLoggingBeforeWithSpan(Span tracerSpan, String logFormatKey, Map<String, Object> loggingContext, ActionLogging.LogType logType, ActionLogging.LogOption option) {
        switch (logType) {
            case BEFORE_AFTER, BEFORE_ONLY -> addTracerTag(tracerSpan, TRACER_TAG_BEFORE_KEY, actionLogger.logBefore(logFormatKey, loggingContext, option));
        }
    }

    private void doActionLoggingAfterWithSpan(Span tracerSpan, String logFormatKey, Map<String, Object> loggingContext, ActionLogging.LogType logType, ActionLogging.LogOption option) {
        switch (logType) {
            case BEFORE_AFTER, AFTER_ONLY -> addTracerTag(tracerSpan, TRACER_TAG_AFTER_KEY, actionLogger.logAfter(logFormatKey, loggingContext, option));
        }
    }

    private void doActionLoggingExceptionWithSpan(Span tracerSpan, String logFormatKey, Map<String, Object> loggingContext, ActionLogging.LogType logType, ActionLogging.LogOption option) {
        switch (logType) {
            case BEFORE_AFTER, AFTER_ONLY -> addTracerTag(tracerSpan, TRACER_TAG_EXCEPTION_KEY, actionLogger.logException(logFormatKey, loggingContext, option));
        }
    }

    private Map<String, Object> buildLoggingContext(ActionLogging logger, ProceedingJoinPoint jp) {
        Map<String, Object> loggingContext = new HashMap<>();
        Map<String, Object> paramMap = new HashMap<>();
        loggingContext.put(LOGGING_PARAM_FIELDNAME, paramMap);

        java.lang.reflect.Parameter[] parameters = ((MethodSignature) jp.getSignature()).getMethod().getParameters();
        paramMap.putAll(
                IntStream.range(0, parameters.length)
                        .filter(idx -> !ArrayUtils.contains(logger.excludeParamClass(), parameters[idx].getType()))
                        .collect(
                                HashMap::new,
                                (map, idx) -> {
                                    Map<String, Object> context = Collections.singletonMap(parameters[idx].getName(), jp.getArgs()[idx]);
                                    try {
                                        map.putAll(mapper.convertValue(context, mapTypeRef));
                                    } catch (IllegalArgumentException ignored) {}
                                },
                                Map::putAll
                        )
        );
        loggingContext.putAll(
                Arrays.stream(logger.constContext())
                        .collect(
                                HashMap::new,
                                (map, p) -> map.put(p.name(), p.value()),
                                Map::putAll
                        )
        );
        return loggingContext;
    }

    private String getSupportedLoggingFormat(String formatKey, String defaultFormat) {

        if(StringUtils.isNotBlank(formatKey)) {
            return supportedLoggingFormat.stream()
                    .filter(pattern -> patternMatches(pattern, formatKey))
                    .findFirst().orElse(null);
        }

        return supportedLoggingFormat.stream()
                .filter(pattern -> patternMatches(pattern, defaultFormat))
                .findFirst().orElse(null);
    }

    private boolean patternMatches(String pattern, String value) {
        if(StringUtils.isNoneBlank(pattern, value)) {
            return value.matches(pattern);
        }
        return false;
    }

    private void addTracerTag(Span tracerSpan, String key, String value) {
        Optional.ofNullable(tracerSpan)
                .ifPresent(s -> s.tag(key, value));
    }

    private String getSpanTraceId(Span tracerSpan) {
        return Optional.ofNullable(tracerSpan.context())
                .map(TraceContext::traceIdString)
                .orElse(null);
    }

    private String getSpanSpanId(Span tracerSpan) {
        return Optional.ofNullable(tracerSpan.context())
                .map(TraceContext::spanIdString)
                .orElse(null);
    }

}
