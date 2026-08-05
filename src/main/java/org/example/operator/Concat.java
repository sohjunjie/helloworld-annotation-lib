package org.example.operator;

import lombok.Setter;
import org.apache.commons.lang3.ArrayUtils;
import org.example.util.MapperContext;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

@Setter
public class Concat implements Operator<String> {

    private Operator[] from;
    private String separator = "";

    @Override
    public String execute(MapperContext context) {
        return ArrayUtils.isEmpty(this.from) ? null : Arrays.stream(this.from)
                .map(operator -> operator.execute(context))
                .filter(Objects::nonNull)
                .map(Objects::toString)
                .collect(Collectors.joining(this.separator));
    }
}
