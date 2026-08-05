package org.example.operator;

import lombok.Setter;
import org.example.util.MapperContext;
import org.example.util.MapperQueryHelper;

import java.util.List;

@Setter
public class ExcludeFields implements Operator<Object> {

    Operator<Object> from;
    List<String> paths;

    @Override
    public Object execute(MapperContext context) {
        Object obj = from.execute(context);
        return MapperQueryHelper.excludeObjectPath(obj, paths);
    }

}
