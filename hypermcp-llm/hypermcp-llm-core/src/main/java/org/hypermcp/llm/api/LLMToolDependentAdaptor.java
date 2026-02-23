package org.hypermcp.llm.api;

import io.modelcontextprotocol.spec.McpSchema;
import java.util.List;
import java.util.function.Function;
import lombok.Builder;
import lombok.NonNull;
import reactor.core.publisher.Flux;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

public interface LLMToolDependentAdaptor {

    void registerTools(List<McpSchema.Tool> tools);

    void registerExecuteTool(Function<McpSchema.CallToolRequest, String> executeTool);

    Response request(@NonNull Request request);

    Flux<StreamEvent> requestStream(@NonNull Request request);

    sealed interface StreamEvent permits StreamEvent.Token, StreamEvent.Completed {

        record Token(String text, Boolean finalResponse) implements StreamEvent {
        }

        record Completed(Response response) implements StreamEvent {
        }
    }

    @Builder
    record Request(
            @NonNull List<Message<String>> conversations,
// last message must be 'user message'(current message) or tool call response
            String previousConversationsId// unique id generated from previous response
    ) {
        public Request {
            if (conversations.isEmpty()) {
                throw new IllegalArgumentException("conversations must not be empty");
            }
        }
    }

    @Builder
    record Response(
            @NonNull Message<String> llmResponse,//this will always be ASSISTANT message, output message
            @NonNull List<Message<String>> conversations,// this includes input conversation + llmResponse
            //some llm like open Ai api stores entire conversation with them for short time, this id can be used to continue conversation rather than sending whole array of messages
            String conversationsId //id representation whole conversation,
    ) {

        public Response {
            if (conversations.isEmpty()) {
                throw new IllegalArgumentException("conversations must not be empty");
            }
        }
    }

}
