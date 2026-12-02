package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Language;
import com.codepilot.common.Severity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Detects duplicated blocks of {@value #WINDOW} or more consecutive meaningful lines
 * (whitespace-normalised, comments removed, trivial lines such as braces and imports ignored).
 */
@Component
public class DuplicationDetector implements StaticAnalyzer {

    static final int WINDOW = 5;
    private static final int MAX_REPORTS = 10;

    @Override
    public String name() {
        return "codepilot-duplication";
    }

    @Override
    public boolean supports(SourceFile file) {
        return file.language() != Language.MIXED;
    }

    @Override
    public List<FindingDraft> analyze(SourceFile file) {
        String[] lines = CommentStripper.strip(file.content(), file.language()).split("\n", -1);
        List<String> normalized = new ArrayList<>();
        List<Integer> originalLine = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String n = lines[i].trim().replaceAll("\\s+", " ");
            if (isMeaningful(n)) {
                normalized.add(n);
                originalLine.add(i + 1);
            }
        }

        Map<String, Integer> firstSeen = new HashMap<>();
        List<FindingDraft> findings = new ArrayList<>();
        int i = 0;
        while (i + WINDOW <= normalized.size() && findings.size() < MAX_REPORTS) {
            String key = String.join("\n", normalized.subList(i, i + WINDOW));
            Integer first = firstSeen.get(key);
            if (first != null && first + WINDOW <= i) {
                int length = WINDOW;
                while (i + length < normalized.size() && first + length < i
                        && normalized.get(first + length).equals(normalized.get(i + length))) {
                    length++;
                }
                int startLine = originalLine.get(i);
                int endLine = originalLine.get(i + length - 1);
                int origStart = originalLine.get(first);
                int origEnd = originalLine.get(first + length - 1);
                findings.add(new FindingDraft(FindingSource.STATIC, "CP-DUP-001", "Duplicated code block",
                        "Lines " + startLine + "-" + endLine + " duplicate lines " + origStart + "-" + origEnd
                                + " (" + length + " statements).",
                        Severity.MEDIUM, FindingCategory.DUPLICATION, file.fileName(), startLine, endLine, null,
                        "Extract the shared logic into a reusable function.", null));
                i += length;
                continue;
            }
            firstSeen.putIfAbsent(key, i);
            i++;
        }
        return findings;
    }

    private static boolean isMeaningful(String line) {
        if (line.length() < 8) {
            return false;
        }
        return !(line.startsWith("import ") || line.startsWith("from ") || line.startsWith("package ")
                || line.startsWith("@") || line.matches("[{}()\\[\\];,]+"));
    }
}
