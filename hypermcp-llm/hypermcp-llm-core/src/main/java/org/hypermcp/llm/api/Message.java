package org.hypermcp.llm.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.NonNull;

/**
 * Created by: Sharan MH
 * on: 20/02/26
 */

public record Message<T>(
        @NonNull String messageId,
        @NonNull T content,
        @NonNull Role role,
        @NonNull Instant creationTime,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<AssistantToolCall> assistantToolCalls// to track the tool calls executed to generate ASSISTANT message
) {

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Message<?> message = (Message<?>) o;
        return Objects.equals(messageId, message.messageId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(messageId);
    }

    public Message {
        if (!role.equals(Role.ASSISTANT) && assistantToolCalls != null) {
            throw new IllegalArgumentException("only ASSISTANT Messages can have assistantToolCalls fields");
        }
    }

    public enum Role {
        USER,
        SYSTEM,
        ASSISTANT,
    }

    public record AssistantToolCall(
            @NonNull Type type,
            @NonNull String functionName,
            @NonNull String arguments
    ) {
        public enum Type {
            REQUEST,
            RESPONSE
        }
    }


    public static <T> Message<T> assistantMessage(T content, List<AssistantToolCall> assistantToolCalls) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.ASSISTANT, Instant.now(), assistantToolCalls);
    }

    public static Message<String> assistantMessage(String content, List<AssistantToolCall> assistantToolCalls) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.ASSISTANT, Instant.now(), assistantToolCalls);
    }

    public static <T> Message<T> assistantMessage(T content) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.ASSISTANT, Instant.now(), Collections.emptyList());
    }

    public static Message<String> assistantMessage(String content) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.ASSISTANT, Instant.now(), Collections.emptyList());
    }

    public static <T> Message<T> userMessage(T content) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.USER, Instant.now(), null);
    }

    public static Message<String> userMessage(String content) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.USER, Instant.now(), null);
    }

    public static <T> Message<T> systemMessage(T content) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.SYSTEM, Instant.now(), null);
    }

    public static Message<String> systemMessage(String content) {
        return new Message<>(UUID.randomUUID().toString(), content, Role.SYSTEM, Instant.now(), null);
    }

}
