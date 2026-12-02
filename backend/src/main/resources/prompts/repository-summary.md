Task: produce a repository-level analysis of the GitHub repository "{{repository}}".

You are given the repository's file tree (paths only) and the contents of the files the user selected.
Describe what the repository does, its architecture, the technologies used, strengths and risks, and report the most
important issues across the selected files (set fileName on every finding; line numbers refer to that file).
Base conclusions only on what is provided; mention when a conclusion is uncertain because files were not included.

Deterministic static findings already reported for these files (do not repeat them):
{{staticFindings}}

{{tree}}

{{files}}
