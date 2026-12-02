package com.codepilot.github;

import com.codepilot.ai.AiProviderException;
import com.codepilot.ai.AiResponse;
import com.codepilot.ai.AiResponseValidator;
import com.codepilot.ai.AiService;
import com.codepilot.ai.model.AiRepositorySummary;
import com.codepilot.analysis.ActivityService;
import com.codepilot.analysis.AnalysisFinding;
import com.codepilot.analysis.AnalysisHistory;
import com.codepilot.analysis.AnalysisMapper;
import com.codepilot.analysis.AnalysisStatus;
import com.codepilot.analysis.CodeAnalysis;
import com.codepilot.analysis.CodeAnalysisRepository;
import com.codepilot.analysis.QualityScoreCalculator;
import com.codepilot.analysis.SecretRedactor;
import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.staticanalysis.SourceFile;
import com.codepilot.analysis.staticanalysis.StaticAnalysisService;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.Language;
import com.codepilot.config.AiProperties;
import com.codepilot.config.GitHubProperties;
import com.codepilot.exception.ApiException;
import com.codepilot.github.dto.GitHubDtos.AddRepositoryRequest;
import com.codepilot.github.dto.GitHubDtos.AuthorizeUrlResponse;
import com.codepilot.github.dto.GitHubDtos.ConnectionStatus;
import com.codepilot.github.dto.GitHubDtos.RemoteRepository;
import com.codepilot.github.dto.GitHubDtos.RepositoryTree;
import com.codepilot.github.dto.GitHubDtos.SavedRepository;
import com.codepilot.github.dto.GitHubDtos.TreeNode;
import com.codepilot.security.JwtService;
import com.codepilot.security.TokenEncryptor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class GitHubService {

    private static final Logger log = LoggerFactory.getLogger(GitHubService.class);
    private static final Pattern SAFE_PATH = Pattern.compile("^[A-Za-z0-9_./ @+-]+$");
    private static final int MAX_TREE_ENTRIES = 5000;

    private final GitHubClient client;
    private final GitHubProperties properties;
    private final AiProperties aiProperties;
    private final ConnectedAccountRepository accounts;
    private final GitRepositoryRepository repositories;
    private final CodeAnalysisRepository analyses;
    private final TokenEncryptor encryptor;
    private final JwtService jwtService;
    private final SensitiveFileFilter fileFilter;
    private final StaticAnalysisService staticAnalysis;
    private final AiService ai;
    private final AiResponseValidator validator;
    private final QualityScoreCalculator scoreCalculator;
    private final SecretRedactor redactor;
    private final AnalysisMapper mapper;
    private final ActivityService activity;
    private final TransactionTemplate tx;

    public GitHubService(GitHubClient client, GitHubProperties properties, AiProperties aiProperties,
                         ConnectedAccountRepository accounts, GitRepositoryRepository repositories,
                         CodeAnalysisRepository analyses, TokenEncryptor encryptor, JwtService jwtService,
                         SensitiveFileFilter fileFilter, StaticAnalysisService staticAnalysis, AiService ai,
                         AiResponseValidator validator, QualityScoreCalculator scoreCalculator,
                         SecretRedactor redactor, AnalysisMapper mapper, ActivityService activity,
                         TransactionTemplate tx) {
        this.client = client;
        this.properties = properties;
        this.aiProperties = aiProperties;
        this.accounts = accounts;
        this.repositories = repositories;
        this.analyses = analyses;
        this.encryptor = encryptor;
        this.jwtService = jwtService;
        this.fileFilter = fileFilter;
        this.staticAnalysis = staticAnalysis;
        this.ai = ai;
        this.validator = validator;
        this.scoreCalculator = scoreCalculator;
        this.redactor = redactor;
        this.mapper = mapper;
        this.activity = activity;
        this.tx = tx;
    }

    // ------------------------------------------------------------------ OAuth

    @Transactional(readOnly = true)
    public ConnectionStatus status(Long userId) {
        return accounts.findByUserIdAndProvider(userId, ConnectedAccount.GITHUB)
                .map(a -> new ConnectionStatus(properties.isOAuthConfigured(), true, a.getProviderLogin(),
                        a.getAvatarUrl(), a.getScopes(), hasPrivateScope(a.getScopes()), a.getCreatedAt()))
                .orElse(new ConnectionStatus(properties.isOAuthConfigured(), false, null, null, null, false, null));
    }

    public AuthorizeUrlResponse authorizeUrl(Long userId, boolean privateAccess) {
        if (!properties.isOAuthConfigured()) {
            throw ApiException.serviceUnavailable("GITHUB_NOT_CONFIGURED",
                    "GitHub OAuth is not configured. Set GITHUB_CLIENT_ID and GITHUB_CLIENT_SECRET.");
        }
        // Least privilege: read:user for public repositories; 'repo' only when private access is requested.
        String scope = privateAccess ? "read:user repo" : "read:user";
        return new AuthorizeUrlResponse(client.authorizeUrl(jwtService.issueOAuthState(userId, privateAccess), scope));
    }

    /** Handles the OAuth redirect and returns the frontend URL the browser should be sent to. */
    public String handleCallback(String code, String state, String error) {
        String target = properties.frontendUrl() + "/github";
        if (error != null) {
            return redirect(target, "error", "access_denied");
        }
        Long userId = jwtService.parseOAuthState(state).orElse(null);
        if (userId == null || code == null || code.isBlank()) {
            return redirect(target, "error", "invalid_state");
        }
        try {
            GitHubClient.TokenResult token = client.exchangeCode(code);
            GitHubClient.GitHubUser user = client.currentUser(token.accessToken());
            tx.executeWithoutResult(status -> {
                ConnectedAccount account = accounts.findByUserIdAndProvider(userId, ConnectedAccount.GITHUB)
                        .orElseGet(() -> new ConnectedAccount(userId, ConnectedAccount.GITHUB));
                account.update(user.id(), user.login(), user.avatarUrl(), encryptor.encrypt(token.accessToken()),
                        token.scope());
                accounts.save(account);
            });
            return redirect(target, "connected", "1");
        } catch (RuntimeException ex) {
            log.warn("GitHub OAuth callback failed: {}", ex.getMessage());
            return redirect(target, "error", "exchange_failed");
        }
    }

    public void disconnect(Long userId) {
        ConnectedAccount account = accounts.findByUserIdAndProvider(userId, ConnectedAccount.GITHUB)
                .orElseThrow(() -> ApiException.notFound("GitHub connection"));
        if (properties.isOAuthConfigured()) {
            client.revokeGrant(encryptor.decrypt(account.getAccessTokenEncrypted()));
        }
        tx.executeWithoutResult(status -> accounts.deleteById(account.getId()));
    }

    // ------------------------------------------------------------------ Repositories

    public List<RemoteRepository> listRemoteRepositories(Long userId, int page) {
        String token = token(userId).orElseThrow(() -> ApiException.badRequest("Connect your GitHub account first"));
        Set<Long> saved = repositories.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(GitRepository::getGithubId).collect(Collectors.toSet());
        return client.listUserRepos(token, Math.max(page, 1)).stream()
                .map(r -> new RemoteRepository(r.id(), r.fullName(), r.description(), r.defaultBranch(), r.language(),
                        r.isPrivate(), r.htmlUrl(), r.stars(), r.updatedAt(), saved.contains(r.id())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SavedRepository> savedRepositories(Long userId) {
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Object[] row : analyses.countByRepository(userId)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return repositories.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(r -> toSaved(r, counts.getOrDefault(r.getId(), 0L)))
                .toList();
    }

    public SavedRepository addRepository(Long userId, AddRepositoryRequest request) {
        String[] parts = request.fullName().split("/", 2);
        String token = token(userId).orElse(null);
        GitHubClient.RepoInfo info = client.getRepo(token, parts[0], parts[1]);
        return tx.execute(status -> {
            GitRepository repo = repositories.findByUserIdAndGithubId(userId, info.id())
                    .orElseGet(() -> new GitRepository(userId, info.id()));
            repo.updateFrom(info);
            repositories.save(repo);
            return toSaved(repo, 0);
        });
    }

    @Transactional
    public void removeRepository(Long userId, Long repositoryId) {
        GitRepository repo = repositories.findByIdAndUserId(repositoryId, userId)
                .orElseThrow(() -> ApiException.notFound("Repository"));
        repositories.delete(repo);
    }

    public RepositoryTree tree(Long userId, Long repositoryId) {
        GitRepository repo = repositories.findByIdAndUserId(repositoryId, userId)
                .orElseThrow(() -> ApiException.notFound("Repository"));
        GitHubClient.Tree tree = client.getTree(token(userId).orElse(null), repo.getFullName(), repo.getDefaultBranch());
        List<TreeNode> nodes = new ArrayList<>();
        int hidden = 0;
        for (GitHubClient.TreeEntry e : tree.entries()) {
            if (fileFilter.isIgnored(e.path())) {
                continue;
            }
            if (fileFilter.isSensitive(e.path())) {
                hidden++;
                continue;
            }
            Language language = "blob".equals(e.type()) ? Language.fromFileName(e.path()).orElse(null) : null;
            boolean supported = language != null && e.size() <= properties.maxFileBytes();
            nodes.add(new TreeNode(e.path(), "tree".equals(e.type()) ? "dir" : "file", e.size(), supported,
                    language == null ? null : language.name()));
            if (nodes.size() >= MAX_TREE_ENTRIES) {
                break;
            }
        }
        return new RepositoryTree(repo.getId(), repo.getFullName(), repo.getDefaultBranch(), nodes, hidden,
                tree.truncated() || nodes.size() >= MAX_TREE_ENTRIES);
    }

    // ------------------------------------------------------------------ Repository analysis

    public AnalysisDetailResponse analyze(Long userId, Long repositoryId, List<String> requestedPaths) {
        long start = System.nanoTime();
        GitRepository repo = repositories.findByIdAndUserId(repositoryId, userId)
                .orElseThrow(() -> ApiException.notFound("Repository"));
        List<String> paths = validatePaths(requestedPaths);
        String token = token(userId).orElse(null);

        GitHubClient.Tree tree = client.getTree(token, repo.getFullName(), repo.getDefaultBranch());
        Map<String, Long> blobs = tree.entries().stream().filter(e -> "blob".equals(e.type()))
                .collect(Collectors.toMap(GitHubClient.TreeEntry::path, GitHubClient.TreeEntry::size, (a, b) -> a));

        List<SourceFile> files = new ArrayList<>();
        for (String path : paths) {
            Long size = blobs.get(path);
            if (size == null) {
                throw ApiException.badRequest("File not found in repository: " + path);
            }
            if (size > properties.maxFileBytes()) {
                throw ApiException.badRequest("File too large: " + path);
            }
            Language language = Language.fromFileName(path)
                    .orElseThrow(() -> ApiException.badRequest("Unsupported file type: " + path));
            String content = client.getFileContent(token, repo.getFullName(), path, repo.getDefaultBranch())
                    .replace("\r\n", "\n");
            files.add(new SourceFile(path, language, content));
        }

        // Deterministic analysis per file
        List<FindingDraft> findings = new ArrayList<>();
        Set<String> tools = new LinkedHashSet<>();
        int totalLines = 0;
        Map<String, Integer> lineCounts = new LinkedHashMap<>();
        List<Map<String, Object>> fileSummaries = new ArrayList<>();
        for (SourceFile file : files) {
            StaticAnalysisService.Result result = staticAnalysis.analyze(file);
            findings.addAll(result.findings());
            tools.addAll(result.toolsUsed());
            totalLines += file.lineCount();
            lineCounts.put(file.fileName(), file.lineCount());
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("path", file.fileName());
            summary.put("language", file.language().name());
            summary.put("lines", file.lineCount());
            summary.put("staticFindings", result.findings().size());
            fileSummaries.add(summary);
        }
        List<FindingDraft> staticFindings = List.copyOf(findings);

        // AI repository summary, within the input budget
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("repository", repo.getFullName());
        result.put("branch", repo.getDefaultBranch());
        result.put("files", fileSummaries);
        result.put("staticTools", tools);
        String summary;
        String error = null;
        AiResponse<AiRepositorySummary> usage = null;
        try {
            StringBuilder filesBlock = new StringBuilder();
            List<String> omitted = new ArrayList<>();
            int budget = aiProperties.maxInputChars();
            for (SourceFile file : files) {
                String block = "File: " + file.fileName() + "\n"
                        + ai.prompts().untrustedCode("file", redactor.redact(file.content())) + "\n\n";
                if (filesBlock.length() + block.length() > budget) {
                    omitted.add(file.fileName());
                    continue;
                }
                filesBlock.append(block);
            }
            result.put("filesOmittedFromAi", omitted);
            String treeListing = tree.entries().stream()
                    .filter(e -> fileFilter.isAllowed(e.path()))
                    .map(e -> ("tree".equals(e.type()) ? "[dir] " : "") + e.path())
                    .limit(400)
                    .collect(Collectors.joining("\n"));
            usage = ai.generate("repository-summary", Map.of(
                    "repository", repo.getFullName(),
                    "staticFindings", formatStatic(staticFindings),
                    "tree", ai.prompts().untrusted("file_tree", treeListing),
                    "files", filesBlock.toString()), AiRepositorySummary.class);
            AiRepositorySummary value = usage.value();
            summary = validator.requireText(value.summary(), "summary");
            result.put("architecture", value.architecture() == null ? "" : value.architecture());
            result.put("technologies", validator.stringList(value.technologies(), 20));
            result.put("strengths", validator.stringList(value.strengths(), 10));
            result.put("risks", validator.stringList(value.risks(), 10));
            findings.addAll(validator.findingsForFiles(value.findings(), lineCounts));
        } catch (AiProviderException ex) {
            error = ex.getMessage();
            summary = "Static analysis of " + files.size() + " file(s) found " + staticFindings.size()
                    + " issue(s). AI repository summary was unavailable.";
        }

        Set<Language> languages = files.stream().map(SourceFile::language).collect(Collectors.toSet());
        Language language = languages.size() == 1 ? languages.iterator().next() : Language.MIXED;
        int score = scoreCalculator.score(staticFindings, totalLines);
        int lines = totalLines;
        String finalSummary = summary;
        String finalError = error;
        AiResponse<AiRepositorySummary> finalUsage = usage;
        String hash = sha256(files.stream().map(f -> f.fileName() + "\n" + f.content()).collect(Collectors.joining("\n")));

        return tx.execute(status -> {
            CodeAnalysis analysis = new CodeAnalysis(userId, AnalysisType.REPOSITORY, language,
                    repo.getFullName() + " (" + files.size() + " file" + (files.size() == 1 ? "" : "s") + ")");
            analysis.setRepositoryId(repo.getId());
            analysis.setSourceCode(null); // repository contents are never stored
            analysis.setSourceHash(hash);
            analysis.setLineCount(lines);
            analysis.setStatus(finalError == null ? AnalysisStatus.COMPLETED : AnalysisStatus.PARTIAL);
            analysis.setSummary(finalSummary);
            analysis.setQualityScore(score);
            analysis.setResultJson(mapper.writeJson(result));
            analysis.setErrorMessage(finalError);
            if (finalUsage != null) {
                analysis.setAiUsage(finalUsage.provider(), finalUsage.model(), finalUsage.inputTokens(),
                        finalUsage.outputTokens());
            }
            findings.forEach(f -> analysis.addFinding(AnalysisFinding.from(f)));
            analysis.setDurationMs((System.nanoTime() - start) / 1_000_000);
            analyses.saveAndFlush(analysis);
            GitRepository managed = repositories.findByIdAndUserId(repositoryId, userId).orElseThrow();
            managed.setLastAnalyzedAt(Instant.now());
            activity.record(userId, analysis.getId(), AnalysisHistory.EventType.REPO_ANALYZED, AnalysisType.REPOSITORY,
                    "Analysed " + files.size() + " file(s) in " + repo.getFullName());
            return mapper.toDetail(analysis);
        });
    }

    List<String> validatePaths(List<String> requested) {
        List<String> paths = requested.stream().map(String::trim).distinct().toList();
        if (paths.size() > properties.maxFilesPerAnalysis()) {
            throw ApiException.badRequest("Select at most " + properties.maxFilesPerAnalysis() + " files per analysis");
        }
        for (String path : paths) {
            if (path.startsWith("/") || path.contains("..") || !SAFE_PATH.matcher(path).matches()) {
                throw ApiException.badRequest("Invalid path: " + path);
            }
            if (!fileFilter.isAllowed(path)) {
                throw ApiException.badRequest("This file cannot be analysed because it may contain secrets: " + path);
            }
        }
        return paths;
    }

    private java.util.Optional<String> token(Long userId) {
        return accounts.findByUserIdAndProvider(userId, ConnectedAccount.GITHUB)
                .map(a -> encryptor.decrypt(a.getAccessTokenEncrypted()));
    }

    private static boolean hasPrivateScope(String scopes) {
        return scopes != null && List.of(scopes.split("[,\\s]+")).contains("repo");
    }

    private static SavedRepository toSaved(GitRepository r, long count) {
        return new SavedRepository(r.getId(), r.getGithubId(), r.getFullName(), r.getDescription(),
                r.getDefaultBranch(), r.getPrimaryLanguage(), r.isPrivateRepo(), r.getHtmlUrl(), r.getStars(),
                r.getLastAnalyzedAt(), count, r.getCreatedAt());
    }

    private static String redirect(String base, String key, String value) {
        return UriComponentsBuilder.fromUriString(base).queryParam(key, value).build().toUriString();
    }

    private static String formatStatic(List<FindingDraft> findings) {
        if (findings.isEmpty()) {
            return "(none)";
        }
        return findings.stream().limit(100)
                .map(f -> "- " + f.fileName() + ":" + (f.lineStart() == null ? "?" : f.lineStart()) + " [" + f.severity()
                        + "] " + f.title())
                .collect(Collectors.joining("\n"));
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
