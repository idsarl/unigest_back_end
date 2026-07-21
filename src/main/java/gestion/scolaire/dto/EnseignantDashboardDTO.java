package gestion.scolaire.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnseignantDashboardDTO {
    private long totalAffectations;
    private long seancesEffectuees;
    private long totalSeances;
}
