package org.hypermcp.server;

import java.lang.annotation.*;
import org.hypermcp.model.HyperMcpStructuredResponse;

/**
 * Created by: Sharan MH
 * on: 16/02/26
 */

public interface HyperMcpTool extends HyperMcpStructuredResponse {

    String getToolName();

    String getToolDescription();


    // if a calls has more than 1 @Tool methods then only last one will be used
    @Target({ElementType.METHOD, ElementType.ANNOTATION_TYPE})
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @interface Tool {
    }
}
