package org.example.config;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.example.LibConstant.DEFAULT_LOGGING_CONTEXT_NAME;

@Getter
@Setter
@ToString
public class SpringLoggingConfig {

    private String encryptKey;
    private String encryptPrefix = "";
    private String encryptSuffix = "";
    private List<String> maskPatterns = Collections.emptyList();
    private String lookupFile;
    private Map<String, LogFormat> logFormat = Collections.emptyMap();

    @Getter
    @Setter
    public static class LogFormat {
        private String before;
        private String after;
        private String exception;
    }

}
