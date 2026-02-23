package org.hypermcp.sample.conversationStorage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import org.hypermcp.client.conversations.InDiskStoredConversation;
import org.hypermcp.llm.api.Message;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 23/02/26
 */

@Component
@Primary
public class ConversationFileStorage implements InDiskStoredConversation {

    private static final Path BASE_DIR = Paths.get("data/conversations");
    private final ObjectMapper objectMapper;

    public ConversationFileStorage(ObjectMapper objectMapper) throws IOException {
        this.objectMapper = objectMapper;
        Files.createDirectories(BASE_DIR);
    }

    @Override
    public Optional<SequencedSet<Message<String>>> getConversations(String conversationId) {
        Path filePath = BASE_DIR.resolve(conversationId + ".json");

        if (!Files.exists(filePath)) {
            return Optional.empty();
        }

        try {
            List<Message<String>> list =
                    objectMapper.readValue(
                            Files.readString(filePath),
                            new TypeReference<List<Message<String>>>() {}
                    );

            SequencedSet<Message<String>> set = new LinkedHashSet<>(list);
            return Optional.of(set);

        } catch (IOException e) {
            throw new RuntimeException("Failed to read conversation file", e);
        }
    }

    @Override
    public void updateEntireConversation(String conversationId, SequencedSet<Message<String>> conversations) {
        Path filePath = BASE_DIR.resolve(conversationId + ".json");

        try {
            objectMapper.writeValue(
                    filePath.toFile(),
                    new ArrayList<>(conversations)
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to write conversation file", e);
        }
    }
}
