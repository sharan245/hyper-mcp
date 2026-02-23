package org.hypermcp.client;

import java.util.*;
import lombok.NonNull;
import org.hypermcp.client.conversations.Conversations;
import org.hypermcp.llm.api.LLMToolDependentAdaptor;
import org.hypermcp.llm.api.Message;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

@Component
public class ConversationalQuestions {
    private final Conversations conversations;
    private final StatelessQuestions statelessQuestions;

    public ConversationalQuestions(
            Conversations conversations,
            StatelessQuestions statelessQuestions
    ) {
        this.conversations = conversations;
        this.statelessQuestions = statelessQuestions;
    }

    public Builder build(@NonNull String conversationId, @NonNull String systemMessage) {
        return new Builder(conversationId, systemMessage, this);
    }

    public static class Builder {
        private final String conversationId;
        private final String systemMessage;
        private final ConversationalQuestions parent;

        public Builder(String conversationId, String systemMessage, ConversationalQuestions parent) {
            this.conversationId = conversationId;
            this.systemMessage = systemMessage;
            this.parent = parent;
        }


        public LLMToolDependentAdaptor.Response answer(
                @NonNull String question) {
            return parent.updateResponse(
                    parent.answer(parent.createConversation(conversationId, systemMessage, question)), conversationId
            );
        }

        public Flux<LLMToolDependentAdaptor.StreamEvent> streamAnswer(
                @NonNull String question) {
            return parent.streamAnswer(
                    parent.createConversation(conversationId, systemMessage, question)
            ).map(event -> {
                if (event instanceof LLMToolDependentAdaptor.StreamEvent.Completed(
                        LLMToolDependentAdaptor.Response response
                )) {
                    //after getting response update in memory
                    return new LLMToolDependentAdaptor.StreamEvent.Completed(parent.updateResponse(response, conversationId));
                }
                return event;
            });
        }
    }

    private LLMToolDependentAdaptor.Response answer(List<Message<String>> messages) {
        return statelessQuestions.answer(messages);
    }

    private Flux<LLMToolDependentAdaptor.StreamEvent> streamAnswer(List<Message<String>> messages) {
        return statelessQuestions.streamAnswer(messages);
    }

    private List<Message<String>> createConversation(
            String conversationId,
            String systemMessage,
            String question
    ) {
        List<Message<String>> conversationList = new ArrayList<>(conversations.getConversations(conversationId));
        if (conversationList.isEmpty()) {
            conversationList.add(Message.systemMessage(systemMessage));
        }
        conversationList.add(Message.userMessage(question));

        return conversationList;
    }

    private LLMToolDependentAdaptor.Response updateResponse(LLMToolDependentAdaptor.Response response, String conversationId) {
        LLMToolDependentAdaptor.Response updatedResponse = LLMToolDependentAdaptor.Response
                .builder()
                .conversations(response.conversations())
                .llmResponse(response.llmResponse())
                .conversationsId(conversationId).build();
        conversations.updateEntireConversation(conversationId, new LinkedHashSet<>(updatedResponse.conversations()));
        return updatedResponse;
    }
}
