package org.example.initializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public class EnvironmentInitializer {

    public static final EnvironmentInitializer DEFAULT_INITIALIZER = new EnvironmentInitializer();

    public EnvironmentInitializerContext initialize() {
        ObjectMapper objectMapper = new ObjectMapper();
        String cfEnvJson = System.getenv("VCAP_APPLICATION");
        if(cfEnvJson != null) {
            return EnvironmentInitializerContext.getCfEnvContext(cfEnvJson);
        }
        return EnvironmentInitializerContext.getDefaultEnvContext();
    }

}
