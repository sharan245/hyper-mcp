package org.hypermcp.client.conversations.impl;

import java.util.Optional;
import java.util.SequencedSet;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.client.conversations.InDiskStoredConversation;
import org.hypermcp.llm.api.Message;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

@Component
@Slf4j
public class DefaultInDiskStoredConversationImpl implements InDiskStoredConversation {
    public static final String DEFAULT_WARN_MSG = "Using DefaultInDiskConversationCacheImpl this is no permanent storage, add a custom impl in mcp client";

    public DefaultInDiskStoredConversationImpl() {
        log.warn(DEFAULT_WARN_MSG);
    }

    public synchronized Optional<SequencedSet<Message<String>>> getConversations(String conversationId) {
        log.warn("cannot get conversation reason: {}", DEFAULT_WARN_MSG);
        return Optional.empty();
    }


    public synchronized void updateEntireConversation(String conversationId, SequencedSet<Message<String>> conversations) {
        log.warn("cannot update conversation reason: {}", DEFAULT_WARN_MSG);
    }

}
