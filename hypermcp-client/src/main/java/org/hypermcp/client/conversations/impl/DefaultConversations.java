package org.hypermcp.client.conversations.impl;

import lombok.extern.slf4j.Slf4j;
import org.hypermcp.client.conversations.AbstractConversations;
import org.hypermcp.client.conversations.InDiskStoredConversation;
import org.hypermcp.client.conversations.InMemoryConversationCache;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

@Slf4j
@Component
public class DefaultConversations extends AbstractConversations {

    public DefaultConversations(
            InMemoryConversationCache inMemoryConversationCache,
            InDiskStoredConversation inDiskStoredConversation
    ) {
        super(inMemoryConversationCache, inDiskStoredConversation);
    }


}
