package org.hypermcp.client.conversations;

import java.util.Optional;
import java.util.SequencedSet;
import org.hypermcp.llm.api.Message;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

// all function below must be thread safe
public interface InMemoryConversationCache {

    // make this thread safe
    Optional<SequencedSet<Message<String>>> getConversations(String conversationId);

    // make this thread safe
    void updateEntireConversation(String conversationId, SequencedSet<Message<String>> conversations);
}
