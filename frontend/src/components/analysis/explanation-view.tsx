import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/states";
import { inline } from "@/components/ui/markdown";
import type { ExplanationResult } from "@/lib/types";

export function ExplanationView({ result }: { result: ExplanationResult }) {
  return (
    <div className="space-y-4">
      <Card>
        <CardHeader title="Overview" />
        <CardBody>
          <p className="whitespace-pre-line text-sm leading-relaxed text-text">{result.overview}</p>
        </CardBody>
      </Card>

      {(result.algorithm?.name || result.algorithm?.description) && (
        <Card>
          <CardHeader title="Algorithm" description={result.algorithm.name || undefined} />
          <CardBody className="space-y-3">
            {result.algorithm.description && <p className="text-sm text-text">{result.algorithm.description}</p>}
            <div className="flex gap-6 text-xs">
              {result.algorithm.timeComplexity && (
                <p>
                  <span className="text-muted">Time </span>
                  <span className="font-mono text-text">{result.algorithm.timeComplexity}</span>
                </p>
              )}
              {result.algorithm.spaceComplexity && (
                <p>
                  <span className="text-muted">Space </span>
                  <span className="font-mono text-text">{result.algorithm.spaceComplexity}</span>
                </p>
              )}
            </div>
          </CardBody>
        </Card>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader title="Execution flow" />
          <CardBody>
            {result.executionFlow.length ? (
              <ol className="list-decimal space-y-1.5 pl-5 text-sm text-text">
                {result.executionFlow.map((step, i) => (
                  <li key={i}>{inline(step)}</li>
                ))}
              </ol>
            ) : (
              <EmptyState title="No flow described" />
            )}
          </CardBody>
        </Card>
        <Card>
          <CardHeader title="Dependencies" />
          <CardBody>
            {result.dependencies.length ? (
              <ul className="space-y-2 text-sm">
                {result.dependencies.map((d) => (
                  <li key={d.name}>
                    <span className="font-mono text-xs text-accent">{d.name}</span>
                    <p className="text-muted">{d.purpose}</p>
                  </li>
                ))}
              </ul>
            ) : (
              <EmptyState title="No external dependencies" />
            )}
          </CardBody>
        </Card>
      </div>

      {result.functions.length > 0 && (
        <Card>
          <CardHeader title="Functions" description={`${result.functions.length} function(s)`} />
          <CardBody className="divide-y divide-border p-0">
            {result.functions.map((fn) => (
              <div key={fn.name + fn.lineStart} className="px-5 py-3">
                <div className="flex items-baseline justify-between gap-3">
                  <code className="text-xs text-accent">{fn.signature || fn.name}</code>
                  {fn.lineStart > 0 && <span className="font-mono text-[11px] text-faint">L{fn.lineStart}</span>}
                </div>
                <p className="mt-1 text-sm text-text">{fn.purpose}</p>
                {(fn.parameters || fn.returns) && (
                  <dl className="mt-2 grid gap-1 text-xs sm:grid-cols-2">
                    {fn.parameters && (
                      <div>
                        <dt className="text-muted">Parameters</dt>
                        <dd className="text-text">{fn.parameters}</dd>
                      </div>
                    )}
                    {fn.returns && (
                      <div>
                        <dt className="text-muted">Returns</dt>
                        <dd className="text-text">{fn.returns}</dd>
                      </div>
                    )}
                  </dl>
                )}
              </div>
            ))}
          </CardBody>
        </Card>
      )}

      {result.lineByLine.length > 0 && (
        <Card>
          <CardHeader title="Line-by-line" />
          <CardBody className="p-0">
            <ol className="divide-y divide-border">
              {result.lineByLine.map((l, i) => (
                <li key={i} className="grid grid-cols-[5rem_1fr] gap-3 px-5 py-2.5 text-sm">
                  <span className="font-mono text-xs text-faint">{l.lineStart === l.lineEnd ? `L${l.lineStart}` : `L${l.lineStart}–${l.lineEnd}`}</span>
                  <span className="text-text">{inline(l.explanation)}</span>
                </li>
              ))}
            </ol>
          </CardBody>
        </Card>
      )}
    </div>
  );
}
