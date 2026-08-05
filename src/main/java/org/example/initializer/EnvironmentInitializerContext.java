package org.example.initializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

@Getter
@AllArgsConstructor
public class EnvironmentInitializerContext {

    enum PLATFORM { PCF, NONE };

    private PLATFORM platform;
    private String namespace;
    private String appid;
    private String appname;

    public static EnvironmentInitializerContext getCfEnvContext(String cfEnvJson) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            Map<String, Object> appData = objectMapper.readValue(cfEnvJson, Map.class);
            return new EnvironmentInitializerContext(PLATFORM.PCF, null, null, null);
        } catch (JsonProcessingException e) {
            return getDefaultEnvContext();
        }
    }

    public static EnvironmentInitializerContext getDefaultEnvContext() {
        return new EnvironmentInitializerContext(PLATFORM.NONE, null, null, null);
    }


}
