import { FormEvent, useEffect, useMemo, useState } from 'react';
import { Check, Clipboard, FileMinus2, MessageSquarePlus, RefreshCw, Sparkles, ThumbsDown, ThumbsUp } from 'lucide-react';
import { EmptyState, LoadingShell, Metric, Panel } from '../../../components/ui';
import {
  analyzeTaskContext,
  getRepositoryOptions,
  RepositoryOption,
  submitTaskContextFeedback,
  TaskContextRecommendation,
} from '../api';

export function TaskContextAnalyzerScreen() {
  const [repositories, setRepositories] = useState<RepositoryOption[]>([]);
  const [repositoryId, setRepositoryId] = useState('');
  const [task, setTask] = useState('');
  const [maxFiles, setMaxFiles] = useState(12);
  const [maxTokens, setMaxTokens] = useState(12000);
  const [includeTests, setIncludeTests] = useState(true);
  const [includeDocs, setIncludeDocs] = useState(true);
  const [includePrompt, setIncludePrompt] = useState(true);
  const [recommendation, setRecommendation] = useState<TaskContextRecommendation | null>(null);
  const [excludedPaths, setExcludedPaths] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  const [initialLoading, setInitialLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState<string | null>(null);
  const [feedbackStatus, setFeedbackStatus] = useState<string | null>(null);

  useEffect(() => {
    getRepositoryOptions()
      .then((options) => {
        setRepositories(options);
        setRepositoryId(options[0]?.repository ?? '');
      })
      .catch((err) => setError(err.message))
      .finally(() => setInitialLoading(false));
  }, []);

  const includedFiles = useMemo(
    () => recommendation?.recommendedFiles.filter((file) => !excludedPaths.includes(file.path)) ?? [],
    [excludedPaths, recommendation],
  );

  const promptBody = useMemo(() => {
    if (!recommendation) return '';
    const readList = includedFiles.length > 0
      ? includedFiles.map((file) => `- ${file.path}`).join('\n')
      : '- None selected';
    return recommendation.optimizedPrompt.body.replace(
      /Read first:\n(?:- .*(?:\n|$))+/,
      `Read first:\n${readList}\n`,
    );
  }, [includedFiles, recommendation]);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    setFeedbackStatus(null);
    analyzeTaskContext({
      repositoryId: repositoryId || undefined,
      task,
      options: { maxFiles, maxEstimatedTokens: maxTokens, includeTests, includeDocs, includePrompt },
    })
      .then((result) => {
        setRecommendation(result);
        setExcludedPaths([]);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  const copy = async (label: string, value: string) => {
    await navigator.clipboard.writeText(value);
    setCopied(label);
    window.setTimeout(() => setCopied(null), 1600);
  };

  const submitFeedback = (filePath: string | undefined, feedbackType: string) => {
    if (!recommendation) return;
    setFeedbackStatus(null);
    submitTaskContextFeedback(recommendation.recommendationId, { filePath, feedbackType })
      .then(() => setFeedbackStatus('Feedback saved'))
      .catch((err) => setFeedbackStatus(err.message));
  };

  if (initialLoading) return <LoadingShell />;

  return (
    <div className="task-context-analyzer">
      <section className="task-context-controls">
        <Panel title="Task Context Analyzer" description="Generate a focused context plan before starting an agent session.">
          <form className="task-context-form" onSubmit={submit}>
            <label>
              <span>Repository</span>
              <select value={repositoryId} onChange={(event) => setRepositoryId(event.target.value)}>
                <option value="">Prompt-only analysis</option>
                {repositories.map((repo) => (
                  <option key={repo.repository} value={repo.repository}>{repo.repository}</option>
                ))}
              </select>
            </label>
            <label>
              <span>Task</span>
              <textarea
                value={task}
                onChange={(event) => setTask(event.target.value)}
                placeholder="Add expiry tracking to SmartFreezer"
                rows={5}
              />
            </label>
            <div className="task-context-options">
              <label>
                <span>Max files</span>
                <input type="number" min={1} max={50} value={maxFiles} onChange={(event) => setMaxFiles(Number(event.target.value))} />
              </label>
              <label>
                <span>Max tokens</span>
                <input type="number" min={500} step={500} value={maxTokens} onChange={(event) => setMaxTokens(Number(event.target.value))} />
              </label>
              <label className="task-context-toggle">
                <input type="checkbox" checked={includeTests} onChange={(event) => setIncludeTests(event.target.checked)} />
                <span>Include tests</span>
              </label>
              <label className="task-context-toggle">
                <input type="checkbox" checked={includeDocs} onChange={(event) => setIncludeDocs(event.target.checked)} />
                <span>Include docs</span>
              </label>
              <label className="task-context-toggle">
                <input type="checkbox" checked={includePrompt} onChange={(event) => setIncludePrompt(event.target.checked)} />
                <span>Include prompt</span>
              </label>
            </div>
            <button className="secondary-button" type="submit" disabled={loading || task.trim().length === 0}>
              <RefreshCw size={16} className={loading ? 'spinning' : ''} />
              <span>Analyze Task</span>
            </button>
          </form>
          {repositories.length === 0 && (
            <div className="empty">Select a repository to generate file-level recommendations. You can still generate a generic optimized prompt without repository context.</div>
          )}
          {error && <div className="error">{error}</div>}
        </Panel>
      </section>

      {!recommendation && !loading && (
        <EmptyState title="No recommendation yet" description="Enter a task and analyze it to generate recommended context and a copyable execution prompt." />
      )}

      {recommendation && (
        <>
          <section className="metrics">
            <Metric title="Task Type" value={label(recommendation.classification.taskType)} trend={`${Math.round(recommendation.classification.confidence * 100)}% confidence`} icon={<Sparkles size={16} />} />
            <Metric title="Recommended Context" value={`${recommendation.tokenEstimate.recommendedContextTokens.toLocaleString()} tokens`} trend={`${includedFiles.length} files selected`} icon={<Clipboard size={16} />} />
            <Metric title="Historical Average" value={recommendation.tokenEstimate.historicalAverageTokens?.toLocaleString() ?? 'No history'} trend="Similar local sessions" icon={<RefreshCw size={16} />} />
            <Metric title="Potential Reduction" value={recommendation.tokenEstimate.potentialReductionPercent == null ? 'N/A' : `${recommendation.tokenEstimate.potentialReductionPercent}%`} trend="Estimated context savings" icon={<Check size={16} />} />
          </section>

          <section className="task-context-results">
            <Panel title="Classification" description={recommendation.classification.extractedKeywords.join(', ') || 'No keywords extracted'}>
              <div className="task-context-classification">
                <strong>{label(recommendation.classification.taskType)}</strong>
                {recommendation.classification.domainCandidates.map((domain) => (
                  <span key={domain.name}>{label(domain.name)} · {Math.round(domain.confidence * 100)}%</span>
                ))}
              </div>
            </Panel>

            <Panel title="Recommended Context" description="Remove files before copying the prompt.">
              <div className="task-context-actions">
                <button className="icon-button" type="button" title="Copy file list" onClick={() => copy('files', includedFiles.map((file) => file.path).join('\n'))}>
                  {copied === 'files' ? <Check size={16} /> : <Clipboard size={16} />}
                </button>
              </div>
              <div className="table task-context-table">
                <div className="row header">
                  <span>Path</span>
                  <span>Role</span>
                  <span>Confidence</span>
                  <span>Tokens</span>
                  <span>Reason</span>
                  <span>Actions</span>
                </div>
                {recommendation.recommendedFiles.map((file) => {
                  const excluded = excludedPaths.includes(file.path);
                  return (
                    <div className={`row ${excluded ? 'muted-row' : ''}`} key={file.path}>
                      <span className="title" title={file.path}>{file.path}</span>
                      <span>{label(file.role)}</span>
                      <span>{Math.round(file.confidence * 100)}%</span>
                      <span>{file.estimatedTokens.toLocaleString()}</span>
                      <span title={file.reason}>{file.reason}</span>
                      <span className="task-context-row-actions">
                        <button className="icon-button" type="button" title="Remove from prompt" onClick={() => setExcludedPaths((paths) => paths.includes(file.path) ? paths : [...paths, file.path])}>
                          <FileMinus2 size={15} />
                        </button>
                        <button className="icon-button" type="button" title="Mark useful" onClick={() => submitFeedback(file.path, 'useful')}>
                          <ThumbsUp size={15} />
                        </button>
                        <button className="icon-button" type="button" title="Mark not useful" onClick={() => submitFeedback(file.path, 'incorrect_file')}>
                          <ThumbsDown size={15} />
                        </button>
                      </span>
                    </div>
                  );
                })}
              </div>
              {feedbackStatus && <div className="panel-meta">{feedbackStatus}</div>}
            </Panel>

            <Panel title="Avoided Context" description="Do not inspect unless the task changes.">
              {recommendation.avoidedPaths.length > 0 ? (
                <div className="task-context-avoid-list">
                  {recommendation.avoidedPaths.map((path) => (
                    <div key={path.path}>
                      <strong>{path.path}</strong>
                      <span>{path.reason} · {Math.round(path.confidence * 100)}%</span>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="empty">No avoid-list entries were identified.</div>
              )}
            </Panel>

            <Panel title="Optimized Prompt" description={recommendation.optimizedPrompt.title}>
              <div className="task-context-actions">
                <button className="secondary-button" type="button" onClick={() => copy('prompt', promptBody)}>
                  {copied === 'prompt' ? <Check size={16} /> : <Clipboard size={16} />}
                  <span>Copy Prompt</span>
                </button>
                <button className="secondary-button" type="button" onClick={() => submitFeedback(undefined, 'prompt_too_broad')}>
                  <MessageSquarePlus size={16} />
                  <span>Prompt Too Broad</span>
                </button>
              </div>
              <pre className="task-context-prompt">{promptBody}</pre>
            </Panel>
          </section>
        </>
      )}
    </div>
  );
}

function label(value: string) {
  return value
    .split(/[_-]+/)
    .filter(Boolean)
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}
