package gestion.scolaire.controller;

import org.springframework.web.bind.annotation.*;

import gestion.scolaire.dto.DashboardStatsDTO;
import gestion.scolaire.dto.EnseignantDashboardDTO;
import gestion.scolaire.dto.StatistiquesDTO;
import gestion.scolaire.model.TypePeriode;
import gestion.scolaire.service.StatistiquesService;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import gestion.scolaire.service.DashboardService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final StatistiquesService statistiquesService;

    /**
     * Statistiques globales et financières de l'année sélectionnée (en-tête X-Annee-Id).
     * date        : jour de référence pour l'absentéisme (jour/mois) et les cours ; défaut = aujourd'hui
     * periode + typePeriode : réussite sur une période ; absents = moyenne annuelle
     */
    @GetMapping("/statistiques")
    public StatistiquesDTO getStatistiques(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer periode,
            @RequestParam(required = false) TypePeriode typePeriode) {
        return statistiquesService.getStatistiques(date, periode, typePeriode);
    }

    @GetMapping("/stats")
    public DashboardStatsDTO getStats() {
        return dashboardService.getDashboardStats();
    }

    @GetMapping("/enseignant/{enseignantId}")
    public EnseignantDashboardDTO getEnseignantStats(@PathVariable Long enseignantId) {
        return dashboardService.getEnseignantDashboard(enseignantId);
    }
}
