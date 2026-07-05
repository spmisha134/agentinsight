import { Clipboard, History, MessageSquareText, SplitSquareHorizontal } from 'lucide-react';
import { FormEvent, useEffect, useState } from 'react';
import { Metric, Panel } from '../../../components/ui';
import {
  comparePrompts,
  generatePrompt,
  getPromptHistory,
  PromptComparisonResponse,
  PromptHistoryItem,
  PromptOptimizationResponse,
  PromptReviewResponse,
  PromptSizeMode,
  reviewPrompt,
  TargetAgent,
} from '../api';

type Tab = 'generate' | 'review' | 'compare' | 'history';

export function PromptOptimizationScreen() {
  const [tab, setTab] = useState<Tab>('generate');
  const [targetAgent, setTargetAgent] = useState<TargetAgent>('GEMINI');
  const [sizeMode, setSizeMode] = useState<PromptSizeMode>('BALANCED');
  const [task, setTask] = useState('');
  const [specPath, setSpecPath] = useState('');
  const [generated, setGenerated] = useState<PromptOptimizationResponse | null>(null);
  const [reviewInput, setReviewInput] = useState('');
  const [review, setReview] = useState<PromptReviewResponse | null>(null);
  const [promptA, setPromptA] = useState('');
  const [promptB, setPromptB] = useState('');
  const [comparison, setComparison] = useState<PromptComparisonResponse | null>(null);
  const [history, setHistory] = useState<PromptHistoryItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    getPromptHistory().then(setHistory).catch(() => setHistory([]));
  }, [generated]);

  const submitGenerate = (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    generatePrompt({ task, specPath, targetAgent, sizeMode })
      .then(setGenerated)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  const submitReview = (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    reviewPrompt(reviewInput, targetAgent)
      .then(setReview)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  const submitCompare = (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    comparePrompts(promptA, promptB, targetAgent)
      .then(setComparison)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  return (
    <>
      <section className="metrics">
        <Metric title="Target Agent" value={targetAgent} trend="Agent-specific prompt mode" icon={<MessageSquareText size={16} />} />
        <Metric title="Size Mode" value={sizeMode} trend="Prompt detail control" icon={<SplitSquareHorizontal size={16} />} />
        <Metric title="History" value={String(history.length)} trend="Saved locally" icon={<History size={16} />} />
        <Metric title="Savings" value={`${generated?.estimatedTokenReduction ?? 0}%`} trend="Estimated context reduction" icon={<Clipboard size={16} />} />
      </section>

      <div className="context-tabs prompt-tabs">
        {(['generate', 'review', 'compare', 'history'] as Tab[]).map((item) => (
          <button className={`context-tab ${tab === item ? 'active' : ''}`} key={item} onClick={() => setTab(item)}>
            <span>{label(item)}</span>
            <small>{subtitle(item)}</small>
          </button>
        ))}
      </div>

      {error && <div className="error prompt-error">{error}</div>}

      {tab === 'generate' && (
        <section className="split prompt-layout">
          <Panel title="Generator" description="Create a focused copyable prompt.">
            <form className="prompt-form" onSubmit={submitGenerate}>
              <label>
                <span>Task</span>
                <textarea value={task} onChange={(event) => setTask(event.target.value)} placeholder="Implement specs/194-prompt-optimization-assistant-spec" />
              </label>
              <label>
                <span>Spec Path</span>
                <input value={specPath} onChange={(event) => setSpecPath(event.target.value)} placeholder="specs/194-prompt-optimization-assistant-spec" />
              </label>
              <div className="prompt-controls">
                <select value={targetAgent} onChange={(event) => setTargetAgent(event.target.value as TargetAgent)}>
                  <option value="GEMINI">Gemini</option>
                  <option value="CODEX">Codex</option>
                  <option value="CLAUDE">Claude</option>
                  <option value="GENERIC">Generic</option>
                </select>
                <select value={sizeMode} onChange={(event) => setSizeMode(event.target.value as PromptSizeMode)}>
                  <option value="MINIMAL">Minimal</option>
                  <option value="BALANCED">Balanced</option>
                  <option value="DETAILED">Detailed</option>
                </select>
                <button className="secondary-button" disabled={loading}>Generate</button>
              </div>
            </form>
          </Panel>
          <PromptResult response={generated} />
        </section>
      )}

      {tab === 'review' && (
        <section className="split prompt-layout">
          <Panel title="Prompt Review" description="Find waste, missing context, and missing guardrails.">
            <form className="prompt-form" onSubmit={submitReview}>
              <label>
                <span>Prompt</span>
                <textarea value={reviewInput} onChange={(event) => setReviewInput(event.target.value)} placeholder="Paste an existing prompt" />
              </label>
              <button className="secondary-button" disabled={loading}>Review</button>
            </form>
          </Panel>
          <Panel title="Review Result">
            {review ? (
              <div className="prompt-result">
                <div className="detail-grid">
                  <Metric title="Score" value={String(review.overallScore)} />
                  <Metric title="Waste" value={review.estimatedWasteLevel} />
                  <Metric title="Issues" value={String(review.issues.length)} />
                </div>
                <div className="reference-list">
                  {review.issues.map((issue) => (
                    <div className="reference-item" key={`${issue.type}-${issue.message}`}>
                      <strong>{issue.type.replace(/_/g, ' ')}</strong>
                      <span>{issue.message}</span>
                      <p>{issue.recommendation}</p>
                    </div>
                  ))}
                </div>
                <pre className="prompt-output">{review.suggestedPrompt}</pre>
              </div>
            ) : <div className="empty">Review results will appear here.</div>}
          </Panel>
        </section>
      )}

      {tab === 'compare' && (
        <section className="split prompt-layout">
          <Panel title="Prompt Compare" description="Compare clarity, context efficiency, and validation coverage.">
            <form className="prompt-form" onSubmit={submitCompare}>
              <label><span>Prompt A</span><textarea value={promptA} onChange={(event) => setPromptA(event.target.value)} /></label>
              <label><span>Prompt B</span><textarea value={promptB} onChange={(event) => setPromptB(event.target.value)} /></label>
              <button className="secondary-button" disabled={loading}>Compare</button>
            </form>
          </Panel>
          <Panel title="Comparison Result">
            {comparison ? (
              <div className="prompt-result">
                <div className="detail-grid">
                  <Metric title="Winner" value={comparison.winner} />
                  <Metric title="Prompt A" value={String(comparison.promptAScore)} />
                  <Metric title="Prompt B" value={String(comparison.promptBScore)} />
                </div>
                <div className="reference-list">
                  {comparison.reasons.map((reason) => <div className="reference-item" key={reason}><p>{reason}</p></div>)}
                </div>
              </div>
            ) : <div className="empty">Comparison results will appear here.</div>}
          </Panel>
        </section>
      )}

      {tab === 'history' && (
        <Panel title="Prompt History" description="Generated prompts saved locally.">
          {history.length === 0 ? <div className="empty">No prompt history yet.</div> : (
            <div className="table prompt-history-table">
              <div className="row header"><span>Task</span><span>Agent</span><span>Size</span><span>Mode</span><span>Reduction</span><span>Generated</span></div>
              {history.map((item) => (
                <div className="row" key={item.id}>
                  <span className="title" title={item.task}>{item.task}</span>
                  <span>{item.targetAgent}</span>
                  <span>{item.sizeMode}</span>
                  <span>{item.contextRecommendationMode ?? 'fallback'}</span>
                  <span>{item.estimatedTokenReduction}%</span>
                  <span>{new Date(item.createdAtMs).toLocaleString()}</span>
                </div>
              ))}
            </div>
          )}
        </Panel>
      )}
    </>
  );
}

function PromptResult({ response }: { response: PromptOptimizationResponse | null }) {
  if (!response) {
    return <Panel title="Optimized Prompt"><div className="empty">Generated prompt will appear here.</div></Panel>;
  }
  return (
    <Panel title="Optimized Prompt" description={`${response.targetAgent} · ${response.sizeMode}`}>
      <div className="panel-meta">
        <span>{response.usedContextRecommendations ? `Context ${response.contextRecommendationMode}` : 'Fallback context'}</span>
        <span>{response.estimatedTokenReduction}% estimated reduction</span>
      </div>
      {response.warnings.length > 0 && <div className="context-warning-list">{response.warnings.map((warning) => <span key={warning}>{warning}</span>)}</div>}
      <pre className="prompt-output">{response.prompt}</pre>
      <button className="secondary-button" onClick={() => navigator.clipboard.writeText(response.prompt)}>
        <Clipboard size={16} />
        <span>Copy Prompt</span>
      </button>
      <div className="split prompt-context-lists">
        <ContextList title="Read" items={response.contextToRead} />
        <ContextList title="Avoid" items={response.contextToAvoid} />
      </div>
    </Panel>
  );
}

function ContextList({ title, items }: { title: string; items: string[] }) {
  return (
    <div className="reference-list">
      <strong>{title}</strong>
      {items.length === 0 ? <span className="prompt-muted">None</span> : items.map((item) => <div className="reference-item" key={item}><span>{item}</span></div>)}
    </div>
  );
}

function label(tab: Tab) {
  return {
    generate: 'Generator',
    review: 'Review',
    compare: 'Compare',
    history: 'History',
  }[tab];
}

function subtitle(tab: Tab) {
  return {
    generate: 'Create prompt',
    review: 'Find waste',
    compare: 'Score options',
    history: 'Saved locally',
  }[tab];
}
