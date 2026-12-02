package com.codepilot.github;

import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.github.dto.GitHubDtos.AddRepositoryRequest;
import com.codepilot.github.dto.GitHubDtos.AnalyzeRepositoryRequest;
import com.codepilot.github.dto.GitHubDtos.AuthorizeUrlResponse;
import com.codepilot.github.dto.GitHubDtos.ConnectionStatus;
import com.codepilot.github.dto.GitHubDtos.RemoteRepository;
import com.codepilot.github.dto.GitHubDtos.RepositoryTree;
import com.codepilot.github.dto.GitHubDtos.SavedRepository;
import com.codepilot.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/github")
@Tag(name = "GitHub")
public class GitHubController {

    private final GitHubService service;

    public GitHubController(GitHubService service) {
        this.service = service;
    }

    @GetMapping("/status")
    @Operation(summary = "GitHub connection status (never includes the token)")
    public ConnectionStatus status() {
        return service.status(CurrentUser.id());
    }

    @PostMapping("/oauth/authorize")
    @Operation(summary = "Start the GitHub OAuth flow; returns the GitHub authorization URL")
    public AuthorizeUrlResponse authorize(@RequestParam(defaultValue = "false") boolean privateAccess) {
        return service.authorizeUrl(CurrentUser.id(), privateAccess);
    }

    @GetMapping("/oauth/callback")
    @Operation(summary = "OAuth redirect target (called by GitHub, not by clients)")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(service.handleCallback(code, state, error)))
                .build();
    }

    @DeleteMapping("/connection")
    @Operation(summary = "Disconnect GitHub and revoke the stored token")
    public ResponseEntity<Void> disconnect() {
        service.disconnect(CurrentUser.id());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/remote-repos")
    @Operation(summary = "Repositories accessible through the connected GitHub account")
    public List<RemoteRepository> remote(@RequestParam(defaultValue = "1") int page) {
        return service.listRemoteRepositories(CurrentUser.id(), page);
    }

    @GetMapping("/repos")
    @Operation(summary = "Repositories the user has selected for analysis")
    public List<SavedRepository> saved() {
        return service.savedRepositories(CurrentUser.id());
    }

    @PostMapping("/repos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Select a repository (owner/name); public repositories work without a connected account")
    public SavedRepository add(@Valid @RequestBody AddRepositoryRequest request) {
        return service.addRepository(CurrentUser.id(), request);
    }

    @DeleteMapping("/repos/{id}")
    @Operation(summary = "Remove a selected repository")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        service.removeRepository(CurrentUser.id(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/repos/{id}/tree")
    @Operation(summary = "Repository file tree (sensitive files are hidden)")
    public RepositoryTree tree(@PathVariable Long id) {
        return service.tree(CurrentUser.id(), id);
    }

    @PostMapping("/repos/{id}/analyze")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Analyse explicitly selected files and produce a repository-level summary")
    public AnalysisDetailResponse analyze(@PathVariable Long id, @Valid @RequestBody AnalyzeRepositoryRequest request) {
        return service.analyze(CurrentUser.id(), id, request.paths());
    }
}
