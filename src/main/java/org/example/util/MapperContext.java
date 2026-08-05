package org.example.util;

import com.jayway.jsonpath.DocumentContext;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;

@Getter
@Builder
public class MapperContext {

    private DocumentContext documentContext;
    Map<String, Map<String, String>> lookup;

}
