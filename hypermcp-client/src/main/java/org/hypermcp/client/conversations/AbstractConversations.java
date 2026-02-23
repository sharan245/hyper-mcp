package org.hypermcp.client.conversations;

import java.util.LinkedHashSet;
import java.util.SequencedSet;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.api.Message;
import org.hypermcp.model.backgroundTasks.ReactiveBackgroundExecutor;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

// all function below must be thread safe
@Slf4j
public abstract class AbstractConversations implements Conversations{
    private final InMemoryConversationCache inMemoryConversationCache;
    private final InDiskStoredConversation inDiskStoredConversation;

    protected AbstractConversations(
            InMemoryConversationCache inMemoryConversationCache,
            InDiskStoredConversation inDiskStoredConversation
    ) {
        this.inMemoryConversationCache = inMemoryConversationCache;
        this.inDiskStoredConversation = inDiskStoredConversation;
    }


    @Override
    public synchronized SequencedSet<Message<String>> getConversations(@NonNull String conversationId) {
        return inMemoryConversationCache
                .getConversations(conversationId)
                .orElseGet(()->{
                    log.trace("conversation id {} not present in memory, searching in disk",conversationId);
                    return inDiskStoredConversation
                            .getConversations(conversationId)
                            .map(conversation -> {
                                //store in memory
                                inMemoryConversationCache.updateEntireConversation(conversationId, conversation);
                                return conversation;
                            }).orElseGet(LinkedHashSet::new);
                });
    }

    @Override
    public synchronized void updateEntireConversation(@NonNull String conversationId,@NonNull SequencedSet<Message<String>> conversations) {
        inMemoryConversationCache.updateEntireConversation(conversationId,conversations);
        //adding disk task to background job
        ReactiveBackgroundExecutor.submit(
                ()->inDiskStoredConversation.updateEntireConversation(conversationId,conversations)
        );
    }

}
