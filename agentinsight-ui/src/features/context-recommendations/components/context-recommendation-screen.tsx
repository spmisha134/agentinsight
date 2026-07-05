import { FormEvent, ReactNode, useEffect, useMemo, useState } from 'react';
import { ChevronDown, FileCode2, GitBranch, History, ListFilter, RefreshCw, ShieldCheck } from 'lucide-react';
import { EmptyState, LoadingShell, Metric, Panel } from '../../../components/ui';
import {
  ContextRecommendationItem,
  ContextRecommendationOverview,
  ContextRecommendationQuery,
  ContextRecommendationResponse,
  DependencyInsightsResponse,
  getContextRecommendationOverview,
  getContextRecommendations,
  getContextRecommendationsFromSpecFile,
  getDependencyInsights,
  getSpecPathOptions,
  getSimilarTasks,
  SimilarTaskResponse,
  SpecPathOption,
} from '../api';

const initialQuery: ContextRecommendationQuery = {
  task: '',
  specPath: '',
  limit: 25,
};

export function ContextRecommendationScreen() {
  const [form, setForm] = useState(initialQuery);
  const [query, setQuery] = useState(initialQuery);
  const [overview, setOverview] = useState<ContextRecommendationOverview | null>(null);
  const [recommendations, setRecommendations] = useState<ContextRecommendationResponse | null>(null);
  const [similarTasks, setSimilarTasks] = useState<SimilarTaskResponse | null>(null);
  const [dependencies, setDependencies] = useState<DependencyInsightsResponse | null>(null);
  const [specPathOptions, setSpecPathOptions] = useState<SpecPathOption[]>([]);
  const [selectedSpecFile, setSelectedSpecFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getSpecPathOptions()
      .then((options) => {
        setSpecPathOptions(options);
        if (options.length > 0) {
          setForm((current) => current.specPath ? current : { ...current, specPath: options[0].path });
          setQuery((current) => current.specPath ? current : { ...current, specPath: options[0].path });
        }
      })
      .catch(() => setSpecPathOptions([]));
  }, []);

  useEffect(() => {
    setLoading(true);
    setError(null);
    Promise.all([
      getContextRecommendationOverview(query),
      getContextRecommendations(query),
      getSimilarTasks(query),
      getDependencyInsights(query),
    ])
      .then(([nextOverview, nextRecommendations, nextSimilarTasks, nextDependencies]) => {
        setOverview(nextOverview);
        setRecommendations(nextRecommendations);
        setSimilarTasks(nextSimilarTasks);
        setDependencies(nextDependencies);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, [query]);

  const sourceLabel = useMemo(() => sourceFromMode(recommendations?.mode ?? overview?.mode), [overview?.mode, recommendations?.mode]);
  const warnings = [...(overview?.warnings ?? []), ...(recommendations?.warnings ?? []), ...(dependencies?.warnings ?? [])]
    .filter((warning, index, all) => all.indexOf(warning) === index);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (selectedSpecFile) {
      setLoading(true);
      setError(null);
      getContextRecommendationsFromSpecFile(form.task, selectedSpecFile, 25)
        .then((nextRecommendations) => {
          setRecommendations(nextRecommendations);
          setQuery({ ...form, specPath: '', limit: 25 });
        })
        .catch((err) => setError(err.message))
        .finally(() => setLoading(false));
      return;
    }
    setQuery({ ...form, limit: 25 });
  };

  if (loading && !recommendations) return <LoadingShell />;
  if (error && !recommendations) return <div className="error">{error}</div>;

  return (
    <>
      <section className="metrics">
        <Metric title="Recommendation Mode" value={overview?.mode ?? recommendations?.mode ?? 'STATIC'} trend={sourceLabel} icon={<GitBranch size={16} />} />
        <Metric title="Estimated Reduction" value={`${recommendations?.estimatedTokenReduction ?? overview?.estimatedTokenReduction ?? 0}%`} trend="Approximate file-count estimate" icon={<ListFilter size={16} />} />
        <Metric title="Recommended Files" value={String(overview?.recommendedFileCount ?? recommendations?.recommendedItems.length ?? 0)} trend="Likely related context" icon={<FileCode2 size={16} />} />
        <Metric title="Ignored Files" value={String(overview?.ignoredFileCount ?? recommendations?.ignoredItems.length ?? 0)} trend="Likely unnecessary context" icon={<ShieldCheck size={16} />} />
      </section>

      <section className="context-recommendation-layout">
        <Panel title="Generate Recommendations" description={sourceLabel}>
          <form className="context-recommendation-form" onSubmit={submit}>
            <label>
              <span>Task</span>
              <input
                value={form.task}
                onChange={(event) => setForm((current) => ({ ...current, task: event.target.value }))}
                placeholder="Describe the task"
              />
            </label>
            <label>
              <span>Spec File</span>
              <select
                value={form.specPath}
                disabled={specPathOptions.length === 0}
                onChange={(event) => setForm((current) => ({ ...current, specPath: event.target.value }))}
              >
                {specPathOptions.length === 0 && <option value="">No spec files discovered</option>}
                {specPathOptions.map((option) => (
                  <option key={option.path} value={option.path}>{option.path}</option>
                ))}
              </select>
            </label>
            <label>
              <span>Upload Spec File</span>
              <input
                type="file"
                accept=".md,.txt,.yaml,.yml,.json"
                onChange={(event) => setSelectedSpecFile(event.target.files?.[0] ?? null)}
              />
            </label>
            <button className="secondary-button" type="submit" disabled={loading}>
              <RefreshCw size={16} className={loading ? 'spinning' : ''} />
              <span>Generate Recommendations</span>
            </button>
          </form>
          <div className="panel-meta context-recommendation-status">
            <span>{sourceLabel}</span>
            <span>Historical Data: {overview?.historicalDataAvailable ? 'Available' : 'Not Available'}</span>
            <span>Repository Analysis: {overview?.repositoryAnalysisAvailable ? 'Available' : 'Unavailable'}</span>
          </div>
          {warnings.length > 0 && (
            <div className="context-warning-list">
              {warnings.map((warning) => <span key={warning}>{warning}</span>)}
            </div>
          )}
        </Panel>
      </section>

      <section className="context-recommendation-accordion">
        <AccordionSection
          title="Recommended Context"
          description="Files and specs likely related to the task."
          count={recommendations?.recommendedItems.length}
          defaultOpen
        >
          {recommendations && recommendations.recommendedItems.length > 0 ? (
            <ContextItemTable items={recommendations.recommendedItems} />
          ) : (
            <EmptyState title="Repository unavailable" description="Static analysis could not find repository context for this request." />
          )}
        </AccordionSection>
        <AccordionSection
          title="Likely Unnecessary Context"
          description="Candidates to avoid loading unless the task changes."
          count={recommendations?.ignoredItems.length}
        >
          {recommendations && recommendations.ignoredItems.length > 0 ? (
            <ContextItemTable items={recommendations.ignoredItems} compact />
          ) : (
            <div className="empty">No likely unnecessary context was identified.</div>
          )}
        </AccordionSection>
        <AccordionSection
          title="Similar Tasks"
          description={similarTasks?.message ?? 'Static repository recommendations are being used.'}
          count={similarTasks?.similarTasks.length}
        >
          {similarTasks && similarTasks.similarTasks.length > 0 ? (
            <div className="reference-list">
              {similarTasks.similarTasks.map((task) => (
                <div className="reference-item" key={task.sessionId}>
                  <strong>{task.taskTitle}</strong>
                  <span><History size={13} /> {new Date(task.createdAt).toLocaleString()} · {task.tokensUsed.toLocaleString()} tokens</span>
                  <p>{task.promptSummary}</p>
                </div>
              ))}
            </div>
          ) : (
            <div className="empty">No historical tasks yet. Static repository recommendations are being used.</div>
          )}
        </AccordionSection>
        <AccordionSection
          title="Dependency Insights"
          description="Lightweight related-component view for the current recommendation."
          count={dependencies?.nodes.length}
        >
          {dependencies && dependencies.nodes.length > 0 ? (
            <div className="dependency-list">
              {dependencies.nodes.map((node) => (
                <div className="reference-item" key={node.path}>
                  <strong>{node.path}</strong>
                  <span>{node.type.replace(/_/g, ' ')}</span>
                </div>
              ))}
            </div>
          ) : (
            <div className="empty">Dependency insights will appear when recommendations are available.</div>
          )}
        </AccordionSection>
      </section>
    </>
  );
}

function AccordionSection({
  title,
  description,
  count,
  defaultOpen = false,
  children,
}: {
  title: string;
  description: string;
  count?: number;
  defaultOpen?: boolean;
  children: ReactNode;
}) {
  return (
    <details className="context-recommendation-accordion-item" open={defaultOpen}>
      <summary>
        <span className="accordion-title">
          <strong>{title}</strong>
          <small>{description}</small>
        </span>
        <span className="accordion-meta">
          {typeof count === 'number' && <span className="badge">{count}</span>}
          <ChevronDown size={18} />
        </span>
      </summary>
      <div className="accordion-body">
        {children}
      </div>
    </details>
  );
}

function ContextItemTable({ items, compact = false }: { items: ContextRecommendationItem[]; compact?: boolean }) {
  return (
    <div className={`table recommendation-table ${compact ? 'recommendation-table-compact' : ''}`}>
      <div className="row header">
        <span>Path</span>
        <span>Type</span>
        <span>Source</span>
        <span>Confidence</span>
        <span>Reason</span>
      </div>
      {items.map((item) => (
        <div className="row" key={`${item.path}-${item.source}`}>
          <span className="title" title={item.path}>{item.path}</span>
          <span>{item.type.replace(/_/g, ' ')}</span>
          <span>{item.source.replace(/_/g, ' ')}</span>
          <span>{Math.round(item.confidence * 100)}%</span>
          <span title={item.reason}>{item.reason}</span>
        </div>
      ))}
    </div>
  );
}

function sourceFromMode(mode?: string) {
  if (mode === 'HYBRID') return 'Using Hybrid Analysis';
  if (mode === 'HISTORICAL') return 'Using Historical Analysis';
  if (mode === 'UNAVAILABLE') return 'Repository unavailable';
  return 'Using Repository Analysis';
}
