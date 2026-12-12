package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.MatchJobRequest;
import com.dota2coach.api.dto.request.XRayJobRequest;
import com.dota2coach.api.dto.response.AiUsageResponse;
import com.dota2coach.api.dto.response.JobResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.JobService;
import com.dota2coach.core.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Raio-X e análise de partida pedidos pelo navegador, que rodam em segundo plano. */
@Validated
@RestController
@RequestMapping("/api/v1")
public class JobController {

    private final JobService jobs;

    public JobController(JobService jobs) {
        this.jobs = jobs;
    }

    /** Começa um Raio-X da conta logada, com a posição principal informada. */
    @PostMapping("/me/raio-x")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse startXRay(@AuthenticationPrincipal SteamPrincipal principal,
            @Valid @RequestBody XRayJobRequest request) {
        return JobResponse.of(jobs.startXRay(accountId(principal), request.diagnose()));
    }

    /** Começa a análise de uma partida da conta logada. */
    @PostMapping("/me/partidas/{matchId}/analise")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobResponse startMatch(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable @Positive long matchId, @Valid @RequestBody MatchJobRequest request) {
        return JobResponse.of(jobs.startMatch(accountId(principal), matchId, request.position(), request.comment()));
    }

    @GetMapping("/jobs/{id}")
    public JobResponse job(@AuthenticationPrincipal SteamPrincipal principal, @PathVariable @Positive long id) {
        return jobs.find(accountId(principal), id).map(JobResponse::of)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa não encontrada."));
    }

    /** Últimos jobs, para o front retomar o andamento depois de recarregar a página. */
    @GetMapping("/me/jobs")
    public List<JobResponse> recentJobs(@AuthenticationPrincipal SteamPrincipal principal) {
        return jobs.recent(accountId(principal)).stream().map(JobResponse::of).toList();
    }

    @GetMapping("/me/uso-ia")
    public AiUsageResponse aiUsage(@AuthenticationPrincipal SteamPrincipal principal) {
        JobService.AiUsage usage = jobs.aiUsage(accountId(principal));
        return new AiUsageResponse(usage.dailyLimit(), usage.usedToday(),
                Math.max(0, usage.dailyLimit() - usage.usedToday()));
    }

    private static long accountId(SteamPrincipal principal) {
        return principal.steamId().accountId();
    }
}
