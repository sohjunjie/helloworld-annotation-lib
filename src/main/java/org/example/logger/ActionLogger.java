package org.example.logger;

import org.example.annotation.ActionLogging;

import java.util.Map;

public interface ActionLogger {

    String logBefore(String logFormatKey, Map<String, Object> context, ActionLogging.LogOption option);
    String logAfter(String logFormatKey, Map<String, Object> context, ActionLogging.LogOption option);
    String logException(String logFormatKey, Map<String, Object> context, ActionLogging.LogOption option);

}
