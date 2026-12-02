package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.FindingDraft;
import java.util.List;

/**
 * A deterministic analyser. Implementations must never execute the analysed code.
 */
public interface StaticAnalyzer {

    String name();

    boolean supports(SourceFile file);

    List<FindingDraft> analyze(SourceFile file);
}
