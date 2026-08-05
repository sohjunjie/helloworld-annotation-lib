package org.example.operator;

import lombok.Setter;
import org.example.util.MapperContext;

@Setter
public class Const implements Operator {

    private Object value;

    @Override
    public Object execute(MapperContext context) {
        return this.value;
    }

}
