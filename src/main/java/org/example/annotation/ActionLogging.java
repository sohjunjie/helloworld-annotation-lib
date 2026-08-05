package org.example.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ActionLogging {

    enum LogType { BEFORE_AFTER, BEFORE_ONLY, AFTER_ONLY }
    enum LogOption { MASK, ENCRYPT, NONE }
    ConstantContext[] constContext() default {};
    String format() default "";
    LogType type() default LogType.BEFORE_AFTER;
    LogOption option() default LogOption.NONE;
    Class<?>[] excludeParamClass() default {};

}
