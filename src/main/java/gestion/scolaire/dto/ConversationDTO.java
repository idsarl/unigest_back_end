package gestion.scolaire.dto;

import java.time.Instant;

import lombok.Data;

@Data
public class ConversationDTO {

    private Long contactId;
    private String contactNom;
    private String contactPrenom;
    private String lastMessage;
    private Instant dateEnvoi;
    private int unreadCount;
    private Long studentId;
    private String studentName;
}
