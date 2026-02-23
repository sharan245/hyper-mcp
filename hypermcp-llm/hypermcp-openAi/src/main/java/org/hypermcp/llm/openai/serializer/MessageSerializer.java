package org.hypermcp.llm.openai.serializer;

import com.openai.models.responses.EasyInputMessage;
import com.openai.models.responses.ResponseFunctionToolCall;
import com.openai.models.responses.ResponseInputItem;
import org.hypermcp.llm.api.Message;

/**
 * Created by: Sharan MH
 * on: 20/02/26
 */

public final class MessageSerializer {

    private MessageSerializer() {

    }

    public static ResponseInputItem inputUserMessage(Message<String> message) {
        return ResponseInputItem.ofEasyInputMessage(EasyInputMessage.builder()
                .role(EasyInputMessage.Role.USER)
                .content(message.content())
                .build());
    }

    public static ResponseInputItem inputSystemMessage(Message<String> message) {
        return ResponseInputItem.ofEasyInputMessage(EasyInputMessage.builder()
                .role(EasyInputMessage.Role.SYSTEM)
                .content(message.content())
                .build());
    }

    public static ResponseInputItem inputAssistantMessage(Message<String> message) {
        return ResponseInputItem.ofEasyInputMessage(EasyInputMessage.builder()
                .role(EasyInputMessage.Role.ASSISTANT)
                .content(message.content())
                .build());
    }

    public static ResponseInputItem inputMessage(Message<String> message) {
        return switch (message.role()) {
            case USER -> inputUserMessage(message);
            case SYSTEM -> inputSystemMessage(message);
            case ASSISTANT -> inputAssistantMessage(message);
        };
    }

    public static Message.AssistantToolCall outputFunctionCallRequestMessage(ResponseFunctionToolCall responseFunctionToolCall) {
        return new Message.AssistantToolCall(
                Message.AssistantToolCall.Type.REQUEST,
                responseFunctionToolCall.name(),
                responseFunctionToolCall.arguments()
        );
    }

    public static Message.AssistantToolCall outputFunctionCallResponseMessage(String name, ResponseInputItem.FunctionCallOutput functionCallOutput) {
        return new Message.AssistantToolCall(
                Message.AssistantToolCall.Type.RESPONSE,
                name,
                functionCallOutput.output().asString()
        );
    }
}
