package org.hypermcp.client.conversations;

import java.util.SequencedSet;
import lombok.NonNull;
import org.hypermcp.llm.api.Message;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

// all function below must be thread safe
public interface Conversations {

    // make this thread safe
    SequencedSet<Message<String>> getConversations(@NonNull String conversationId);

    // make this thread safe
    void updateEntireConversation(@NonNull String conversationId, @NonNull SequencedSet<Message<String>> conversations);

}
