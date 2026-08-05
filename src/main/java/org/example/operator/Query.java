package org.example.operator;

import lombok.Setter;
import org.example.util.MapperContext;
import org.example.util.MapperQueryHelper;

@Setter
public class Query implements Operator<Object> {

    private String path;

    @Override
    public Object execute(MapperContext context) {
        return MapperQueryHelper.readContext(path, context.getDocumentContext());
    }
}
