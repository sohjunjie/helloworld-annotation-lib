package org.example.logger;

public interface LoggingInterceptor {

    String mask(String message);
    String encrypt(String message);

}
