Task: identify potential bugs in the {{language}} code below.

Focus on: null/undefined dereference risks, unhandled exceptions, incorrect conditional logic, off-by-one errors,
unsafe input handling, resource leaks (files, connections, streams), concurrency hazards, common language-specific
mistakes and performance problems that would cause incorrect behaviour at scale.

A deterministic static-analysis engine produced the findings listed below, each with a numeric id.
1. In "staticAssessments", give a verdict for EVERY static finding id: LIKELY_REAL, LIKELY_FALSE_POSITIVE or NEEDS_CONTEXT.
2. In "findings", list only ADDITIONAL potential bugs that the static findings do not already cover.
   Describe the concrete scenario (input or state) that triggers each bug.

Static findings:
{{staticFindings}}

{{code}}
