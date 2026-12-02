Task: perform a code review of the {{language}} code below.

Assess readability, maintainability, potential bugs, performance, code duplication and poor practices.
For each finding provide a title, description, severity, category, line range, explanation, recommended solution and,
where helpful, suggested improved code (only the replacement snippet, not the whole file).

Severity guide: CRITICAL = data loss/security breach/crash in normal use; HIGH = likely bug or serious design flaw;
MEDIUM = maintainability or correctness risk under some conditions; LOW = style/readability; INFO = suggestion.

A deterministic rule engine has already reported the issues listed under "Static findings". Do not repeat them;
report only additional issues.

Static findings:
{{staticFindings}}

{{code}}
