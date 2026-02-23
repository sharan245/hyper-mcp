package org.hypermcp.client.conversations.impl;

import java.util.Optional;
import java.util.SequencedSet;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.client.conversations.InMemoryConversationCache;
import org.hypermcp.llm.api.Message;
import org.hypermcp.model.cache.ConcurrentLRUCache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

@Component
@Slf4j
public class DefaultInMemoryConversationCacheImpl implements InMemoryConversationCache {
    private final ConcurrentLRUCache<String, SequencedSet<Message<String>>> conversationCache;

    public DefaultInMemoryConversationCacheImpl(
            @Value("${hypermcp.client.conversationsCacheLimit:100}") Integer conversationsCacheLimit
    ) {
        log.trace("{} recent conversations will be cached", conversationsCacheLimit);
        conversationCache = new ConcurrentLRUCache<>(conversationsCacheLimit);
    }

    //conversationCache is already thread safe
    @Override
    public Optional<SequencedSet<Message<String>>> getConversations(String conversationId) {
        log.trace("getting conversation from memory for conversationId: {}", conversationId);
        return conversationCache.get(conversationId);
    }

    //conversationCache is already thread safe
    @Override
    public void updateEntireConversation(String conversationId, SequencedSet<Message<String>> conversations) {
        if (log.isTraceEnabled()) {
            log.trace("updating conversation in memory for conversationId: {} conversation: {}", conversationId, conversations);
        }
        conversationCache.put(conversationId, conversations);
    }
}
