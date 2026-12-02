# Static quality score — methodology

The score shown on reviews, bug scans and repository analyses is **deterministic**: the same input
always produces the same score. It is computed by
`backend/src/main/java/com/codepilot/analysis/QualityScoreCalculator.java`.

## Formula

```
penalty = Σ weight(severity)   over STATIC findings only
size    = max(lines, 100) / 100
score   = clamp( round(100 − penalty / size), 0, 100 )
```

| Severity | Weight |
|---|---|
| Critical | 20 |
| High | 10 |
| Medium | 4 |
| Low | 1 |
| Info | 0 |

## Why these choices

* **Only static findings count.** AI findings are valuable but not reproducible (model output can
  vary between runs), so including them would make the score arbitrary.
* **Size normalisation above 100 lines.** A 1,000-line file with three medium issues is healthier
  than a 20-line snippet with the same issues. Files up to 100 lines are not normalised, so small
  snippets are not rewarded for being small.
* **Info findings (e.g. TODOs) carry no penalty**: they are reminders, not defects.

## Worked example

A 60-line Python file with one HIGH (`CP-PY-007`) and three MEDIUM findings:
`penalty = 10 + 3×4 = 22`, `size = 1`, `score = 78`.

The same findings in a 400-line file: `size = 4`, `score = round(100 − 5.5) = 95` (rounded half-up).

## Analytics

The dashboard "average quality score" is the arithmetic mean of the stored scores of all scored
analyses (reviews, bug scans and repository analyses); explanations and test generations have no score.
