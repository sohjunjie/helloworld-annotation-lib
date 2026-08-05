package org.example.initializer;

import brave.Tracer;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.example.config.SpringLoggingConfig;
import org.example.logger.ActionLogger;

@Getter
@AllArgsConstructor
public class LoggingInitializerContext {

    private SpringLoggingConfig loggingConfig;
    private ActionLogger actionLogger;
    private Tracer tracer;

}
