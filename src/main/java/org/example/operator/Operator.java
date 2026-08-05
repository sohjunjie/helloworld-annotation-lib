package org.example.operator;

import org.example.util.MapperContext;

public interface Operator<T> {
    T execute(MapperContext context);
}
