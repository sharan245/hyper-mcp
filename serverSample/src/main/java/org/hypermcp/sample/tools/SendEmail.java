package org.hypermcp.sample.tools;

import lombok.NonNull;
import org.hypermcp.server.HyperMcpTool;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 17/02/26
 */

@Component
public class SendEmail implements HyperMcpTool {
    @Override
    public String getToolName() {
        return "SendEmail";
    }

    @Override
    public String getToolDescription() {
        return "Use this Tool to send Email for given address";
    }

    @Tool
    public String sendEmail(
            @HyperMcpTool.Parm(
                    description = "Receiver email address",
                    pattern = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"
            )
            String toAddress,

            @HyperMcpTool.Parm(description = "Email subject")
            String subject,

            @NonNull
            @HyperMcpTool.Parm(description = "Email body")
            String body
    ) {
        return "Email queued for testing. to=" + toAddress + ", subject=" + subject + ", bodyLength=" + body.length();
    }
}
