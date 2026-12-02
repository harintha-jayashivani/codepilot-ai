package com.codepilot.common;

/**
 * STATIC findings come from deterministic rules/tools and are reproducible.
 * AI findings are model-generated potential issues and must be presented as such.
 */
public enum FindingSource {
    STATIC, AI
}
