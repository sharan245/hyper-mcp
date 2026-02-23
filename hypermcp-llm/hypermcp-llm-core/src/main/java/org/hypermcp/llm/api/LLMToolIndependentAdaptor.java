package org.hypermcp.llm.api;

import java.util.List;
import lombok.Builder;
import lombok.NonNull;
import org.hypermcp.model.HyperMcpStructuredResponse;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

public interface LLMToolIndependentAdaptor {


    Response toolIndependentRequest(@NonNull LLMToolIndependentAdaptor.Request request);

    @Builder
    record Request(
            @NonNull List<Message<String>> conversations,// last message must be 'user message'(current message) or tool call response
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
            @NonNull Message<String> llmResponse,//this will always be ASSISTANT message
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


    <T extends HyperMcpStructuredResponse> StructuredOutputResponse<T> toolIndependentStructuredOutput(@NonNull LLMToolIndependentAdaptor.StructuredOutputRequest<T> request);


    @Builder
    record StructuredOutputRequest<T extends HyperMcpStructuredResponse>(
            @NonNull List<Message<String>> conversations,// last message must be 'user message'(current message) or tool call response
            //note class T must have to string method
            @NonNull Class<T> responseFormat, // in which format response is needed

            String previousConversationsId// unique id generated from previous response
    ) {

        public StructuredOutputRequest {
            if (conversations.isEmpty()) {
                throw new IllegalArgumentException("conversations must not be empty");
            }
        }
    }


    @Builder
    record StructuredOutputResponse<T extends HyperMcpStructuredResponse>(
            @NonNull Message<T> llmResponse,//this will always be ASSISTANT message
            @NonNull Message<String> llmRawResponse, //llmResponse in raw string
            @NonNull List<Message<String>> conversations,// this includes input conversation + llmResponse (in string format)

            //some llm like open Ai api stores entire conversation with them for short time, this id can be used to continue conversation rather than sending whole array of messages
            String conversationsId //id representation whole conversation,
    ) {

        public StructuredOutputResponse {
            if (conversations.isEmpty()) {
                throw new IllegalArgumentException("conversations must not be empty");
            }
        }
    }

}
