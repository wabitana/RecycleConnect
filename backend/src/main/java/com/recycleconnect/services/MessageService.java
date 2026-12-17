package com.recycleconnect.services;

import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Conversation;
import com.recycleconnect.models.Message;
import com.recycleconnect.repositories.ConversationRepository;
import com.recycleconnect.repositories.MessageRepository;
import com.recycleconnect.validators.InputValidator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MessageService {
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final NotificationService notificationService;

    public MessageService(ConversationRepository conversationRepository, MessageRepository messageRepository,
                          NotificationService notificationService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.notificationService = notificationService;
    }

    public List<Conversation> listUserConversations(long userId) {
        return conversationRepository.findByUserId(userId);
    }

    public List<Message> getMessages(long conversationId, long actorId, UserRole actorRole) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("Conversation not found"));
        ensureParticipant(conv, actorId, actorRole);
        messageRepository.markConversationMessagesAsRead(conversationId, actorId);
        return messageRepository.findByConversationId(conversationId);
    }

    public Message sendMessage(long conversationId, long senderId, UserRole senderRole, String body) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("Conversation not found"));
        ensureParticipant(conv, senderId, senderRole);

        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "body", body, "Message", 2000);
        InputValidator.throwIfHasErrors(errors);

        Message msg = messageRepository.create(conversationId, senderId, body.trim());
        conversationRepository.touchLastMessage(conversationId);

        long recipientId = conv.getOwnerId().equals(senderId) ? conv.getRequesterId() : conv.getOwnerId();
        notificationService.notify(recipientId, "NEW_MESSAGE",
                "New message about " + conv.getMaterialTitle(),
                body.trim().length() > 80 ? body.trim().substring(0, 80) + "..." : body.trim(),
                "CONVERSATION",
                conversationId);

        return msg;
    }

    private void ensureParticipant(Conversation conv, long actorId, UserRole actorRole) {
        boolean participant = conv.getOwnerId().equals(actorId) || conv.getRequesterId().equals(actorId);
        if (!participant && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("You do not have access to this conversation");
        }
    }
}
