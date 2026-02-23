package org.hypermcp.sample.tools;

import org.hypermcp.server.HyperMcpTool;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 17/02/26
 */

@Component
public class Calculate implements HyperMcpTool {
    @Override
    public String getToolName() {
        return "Calculate";
    }

    @Override
    public String getToolDescription() {
        return "Use this tool for basic financial and trigonometric calculations";
    }

    @Tool
    public double cosValue(
            @HyperMcpTool.Parm(
                    description = "Angle in radians for cosine calculation",
                    examples = {"0", "1.57079632679", "3.14159265359"})
            double angleInRadians
    ) {
        return Math.cos(angleInRadians);
    }
}
