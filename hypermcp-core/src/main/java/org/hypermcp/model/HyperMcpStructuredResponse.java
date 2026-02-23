package org.hypermcp.model;

import java.lang.annotation.*;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

public interface HyperMcpStructuredResponse {

    //add this to ignore the field from schema
    @Target({ElementType.FIELD, ElementType.PARAMETER})
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @interface Ignore {

    }

    //below functions must be standard function mentioned in https://json-schema.org/
    @Target({ElementType.FIELD, ElementType.PARAMETER})
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @interface Parm {
        String description() default "";

        boolean required() default true;

        //not standard function but llm can still them as instructions
        String[] examples() default {};

        String defaultValue() default "";

        String format() default "";

        //string
        String pattern() default "";//give regex pattern for LLM to understand

        //numeric
        double multipleOf() default Double.NaN;

        double minimum() default Double.NaN;

        double maximum() default Double.NaN;

        double exclusiveMinimum() default Double.NaN;

        double exclusiveMaximum() default Double.NaN;

        //array
        boolean uniqueItems() default false;

        int minItems() default -1;

        int maxItems() default -1;

        int minContains() default -1;

        int maxContains() default -1;
    }
}
