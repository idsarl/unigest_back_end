package gestion.scolaire.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;

@Data
public class MessageDTO {

    private Long id;
    private Long expediteurId;
    private Long destinataireId;
    private String contenu;
    private Instant dateEnvoi;
    private boolean mine;
    private List<String> fichiers = new ArrayList<>();
}
