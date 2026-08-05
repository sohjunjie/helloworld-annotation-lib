package org.example;

public class LibConstant {

    public static final String TRACER_TAG_BEFORE_KEY = "app.action.log.before";
    public static final String TRACER_TAG_AFTER_KEY = "app.action.log.after";
    public static final String TRACER_TAG_EXCEPTION_KEY = "app.action.log.exception";

    public static final String DEFAULT_LOGGING_CONFIG_ENVPARAM = "spring.logging.utils";
    public static final String DEFAULT_LOGGING_CONFIG_PROPPARAM = "spring.logging.utils";
    public static final String DEFAULT_LOGGING_CONFIG_CLASSPATH = "spring-logging.yml";
    public static final String DEFAULT_LOGGING_CONTEXT_NAME = "spring-logging";

    public static final String DEFAULT_BEFORE_LOGGING_FORMAT_CLASPATH = "default-spring-logging-config/before.yml";
    public static final String DEFAULT_AFTER_LOGGING_FORMAT_CLASPATH = "default-spring-logging-config/after.yml";
    public static final String DEFAULT_EXCEPTION_LOGGING_FORMAT_CLASPATH = "default-spring-logging-config/exception.yml";

}
