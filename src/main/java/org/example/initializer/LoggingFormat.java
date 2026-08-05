package org.example.initializer;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;

@Getter
@Builder
public class LoggingFormat {

    private Map<String, Object> beforeFormat;
    private Map<String, Object> afterFormat;
    private Map<String, Object> exceptionFormat;
}
