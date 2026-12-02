package com.codepilot.analysis;

public enum AnalysisStatus {
    /** All stages succeeded. */
    COMPLETED,
    /** Static analysis succeeded but the AI stage failed; static results are still available. */
    PARTIAL,
    FAILED
}
