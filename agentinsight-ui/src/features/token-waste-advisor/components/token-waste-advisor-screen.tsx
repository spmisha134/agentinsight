import { Clipboard, FileText, Gauge, ListChecks, Search, TrendingDown, TriangleAlert } from 'lucide-react';
import { FormEvent, useEffect, useMemo, useState } from 'react';
import { Metric, Panel } from '../../../components/ui';
import { SessionSummary } from '../../sessions/api';
import {
  analyzeInstruction,
  exportWasteReport,
  getSessionWasteReport,
  getTokenWasteOverview,
  getTopWasteCauses,
  getWasteRecommendations,
  getWasteTimeline,
  InstructionAnalysisResponse,
  RecommendedAction,
  TokenWasteOverview,
  TokenWasteReport,
  TopWasteCause,
  WasteCause,
  WasteTimelineEvent,
} from '../api';

type Tab = 'overview' | 'session' | 'instruction' | 'causes' | 'export';

export function TokenWasteAdvisorScreen({ sessions }: { sessions: SessionSummary[] }) {
  const [tab, setTab] = useState<Tab>('overview');
  const [overview, setOverview] = useState<TokenWasteOverview | null>(null);
  const [topCauses, setTopCauses] = useState<TopWasteCause[]>([]);
  const [recommendations, setRecommendations] = useState<RecommendedAction[]>([]);
  const [sessionId, setSessionId] = useState('');
  const [report, setReport] = useState<TokenWasteReport | null>(null);
  const [timeline, setTimeline] = useState<WasteTimelineEvent[]>([]);
  const [instruction, setInstruction] = useState('');
  const [specPath, setSpecPath] = useState('');
  const [targetAgent, setTargetAgent] = useState('CODEX');
  const [analysis, setAnalysis] = useState<InstructionAnalysisResponse | null>(null);
  const [markdown, setMarkdown] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const selectedSession = useMemo(
    () => sessions.find((session) => session.id === sessionId) ?? sessions[0],
    [sessionId, sessions],
  );

  useEffect(() => {
    if (!sessionId && sessions.length > 0) {
      setSessionId(sessions[0].id);
    }
  }, [sessionId, sessions]);

  useEffect(() => {
    Promise.all([getTokenWasteOverview(), getTopWasteCauses(), getWasteRecommendations()])
      .then(([nextOverview, nextCauses, nextRecommendations]) => {
        setOverview(nextOverview);
        setTopCauses(nextCauses);
        setRecommendations(nextRecommendations);
      })
      .catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    if (!selectedSession) {
      return;
    }
    setLoading(true);
    setError(null);
    Promise.all([getSessionWasteReport(selectedSession.id), getWasteTimeline(selectedSession.id), exportWasteReport(selectedSession.id)])
      .then(([nextReport, nextTimeline, nextMarkdown]) => {
        setReport(nextReport);
        setTimeline(nextTimeline);
        setMarkdown(nextMarkdown);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, [selectedSession]);

  const submitInstruction = (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    analyzeInstruction(instruction, specPath, targetAgent)
      .then(setAnalysis)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  return (
    <>
      <section className="metrics">
        <Metric title="Waste Tokens" value={formatNumber(overview?.estimatedWasteTokens ?? 0)} trend="Estimated across recent sessions" icon={<TrendingDown size={16} />} />
        <Metric title="Potential Savings" value={currency(overview?.estimatedPotentialSavings ?? 0)} trend="Directional estimate" icon={<Gauge size={16} />} />
        <Metric title="Waste Ratio" value={percent(overview?.averageWasteRatio ?? 0)} trend="Average analyzed sessions" icon={<TriangleAlert size={16} />} />
        <Metric title="High Waste" value={String(overview?.highWasteSessions ?? 0)} trend="Sessions above 25%" icon={<ListChecks size={16} />} />
      </section>

      <div className="context-tabs token-waste-tabs">
        {(['overview', 'session', 'instruction', 'causes', 'export'] as Tab[]).map((item) => (
          <button className={`context-tab ${tab === item ? 'active' : ''}`} key={item} onClick={() => setTab(item)}>
            <span>{label(item)}</span>
            <small>{subtitle(item)}</small>
          </button>
        ))}
      </div>

      {error && <div className="error prompt-error">{error}</div>}
      {loading && <div className="panel-meta"><span>Loading advisor evidence...</span></div>}

      {tab === 'overview' && (
        <section className="split token-waste-layout">
          <Panel title="Waste Overview" description="Recent sessions analyzed from local parsed data.">
            <div className="detail-grid">
              <Metric title="Sessions" value={String(overview?.totalSessionsAnalyzed ?? 0)} />
              <Metric title="Cache Warnings" value={String(overview?.cacheEfficiencyWarnings ?? 0)} />
              <Metric title="Top Cause" value={pretty(overview?.topCauses[0]?.type ?? 'None')} />
            </div>
            <CauseList causes={overview?.topCauses ?? []} />
          </Panel>
          <Panel title="Recommended Actions" description="Ranked by estimated token saving, confidence, effort, and risk.">
            <ActionList actions={recommendations.slice(0, 6)} />
          </Panel>
        </section>
      )}

      {tab === 'session' && (
        <section className="token-waste-stack">
          <SessionSelector sessions={sessions} sessionId={selectedSession?.id ?? ''} onChange={setSessionId} />
          <SessionReport report={report} timeline={timeline} />
        </section>
      )}

      {tab === 'instruction' && (
        <section className="split token-waste-layout">
          <Panel title="Instruction Analyzer" description="Prompt-only mode for fresh installs or before starting a task.">
            <form className="prompt-form" onSubmit={submitInstruction}>
              <label>
                <span>Instruction</span>
                <textarea value={instruction} onChange={(event) => setInstruction(event.target.value)} placeholder="Implement specs/195-token-waste-advisor-production-spec. Keep changes scoped and validate acceptance criteria." />
              </label>
              <label>
                <span>Spec Path</span>
                <input value={specPath} onChange={(event) => setSpecPath(event.target.value)} placeholder="specs/195-token-waste-advisor-production-spec" />
              </label>
              <div className="prompt-controls">
                <select value={targetAgent} onChange={(event) => setTargetAgent(event.target.value)}>
                  <option value="CODEX">Codex</option>
                  <option value="GEMINI">Gemini</option>
                  <option value="CLAUDE">Claude</option>
                  <option value="GENERIC">Generic</option>
                </select>
                <button className="secondary-button" disabled={loading}>
                  <Search size={16} />
                  <span>Analyze</span>
                </button>
              </div>
            </form>
          </Panel>
          <Panel title="Instruction Findings">
            {analysis ? (
              <div className="token-waste-stack">
                <div className="panel-meta"><span>Evidence {analysis.evidenceQuality}</span><span>{analysis.issues.length} issues</span></div>
                <CauseCards causes={analysis.issues} />
                <ActionList actions={analysis.recommendations} />
                <WarningList warnings={analysis.warnings} />
              </div>
            ) : <div className="empty">Instruction findings will appear here.</div>}
          </Panel>
        </section>
      )}

      {tab === 'causes' && (
        <Panel title="Top Waste Causes" description="Aggregated across recent analyzed sessions.">
          <CauseTable causes={topCauses} />
        </Panel>
      )}

      {tab === 'export' && (
        <section className="token-waste-stack">
          <SessionSelector sessions={sessions} sessionId={selectedSession?.id ?? ''} onChange={setSessionId} />
          <Panel title="Markdown Export" description="Copyable local report with proof, impact, and recommended actions.">
            <button className="secondary-button" onClick={() => navigator.clipboard.writeText(markdown)} disabled={!markdown}>
              <Clipboard size={16} />
              <span>Copy Markdown</span>
            </button>
            <pre className="prompt-output token-waste-export">{markdown || 'Export will appear after a session is selected.'}</pre>
          </Panel>
        </section>
      )}
    </>
  );
}

function SessionSelector({ sessions, sessionId, onChange }: { sessions: SessionSummary[]; sessionId: string; onChange: (value: string) => void }) {
  return (
    <Panel title="Session" description="Select a local session to analyze.">
      <select className="select-control token-waste-session-select" value={sessionId} onChange={(event) => onChange(event.target.value)}>
        {sessions.map((session) => (
          <option key={session.id} value={session.id}>
            {(session.title || session.id).slice(0, 90)} · {formatNumber(session.tokensUsed)} tokens
          </option>
        ))}
      </select>
    </Panel>
  );
}

function SessionReport({ report, timeline }: { report: TokenWasteReport | null; timeline: WasteTimelineEvent[] }) {
  if (!report) {
    return <Panel title="Session Waste Report"><div className="empty">No report is available for this session.</div></Panel>;
  }
  return (
    <div className="token-waste-stack">
      <Panel title="Summary" description="Estimated savings are directional, not guaranteed.">
        <div className="detail-grid">
          <Metric title="Total Tokens" value={formatNumber(report.totalTokens)} />
          <Metric title="Waste Tokens" value={formatNumber(report.estimatedWasteTokens)} />
          <Metric title="Waste Ratio" value={percent(report.wasteRatio)} />
          <Metric title="Evidence" value={report.evidenceQuality} />
        </div>
        <WarningList warnings={report.warnings} />
      </Panel>
      <section className="split token-waste-layout">
        <Panel title="Why This Cost Was High">
          <CauseCards causes={report.topCauses} />
        </Panel>
        <Panel title="Recommended Actions">
          <ActionList actions={report.recommendations} />
        </Panel>
      </section>
      <Panel title="Timeline Evidence" description="Replay-derived events related to waste categories.">
        {timeline.length === 0 ? <div className="empty">No replay timeline evidence is available.</div> : (
          <div className="reference-list">
            {timeline.slice(0, 12).map((event) => (
              <div className="reference-item" key={event.id}>
                <strong>Step {event.sequence} · {event.eventType}</strong>
                <span>{event.relatedPath ?? event.title}</span>
                <p>{event.explanation}</p>
              </div>
            ))}
          </div>
        )}
      </Panel>
    </div>
  );
}

function CauseList({ causes }: { causes: TopWasteCause[] }) {
  if (causes.length === 0) {
    return <div className="empty">No waste causes detected yet.</div>;
  }
  return (
    <div className="reference-list">
      {causes.map((cause) => (
        <div className="reference-item" key={cause.type}>
          <strong>{pretty(cause.type)}</strong>
          <span>{formatNumber(cause.estimatedWasteTokens)} estimated tokens · {cause.sessionCount} sessions</span>
          <p>{cause.recommendedFix}</p>
        </div>
      ))}
    </div>
  );
}

function CauseCards({ causes }: { causes: WasteCause[] }) {
  if (causes.length === 0) {
    return <div className="empty">No issues detected with available evidence.</div>;
  }
  return (
    <div className="reference-list">
      {causes.map((cause) => (
        <div className="reference-item" key={`${cause.type}-${cause.explanation}`}>
          <strong>{pretty(cause.type)} · {cause.severity}</strong>
          <span>{formatNumber(cause.estimatedWasteTokens)} estimated waste tokens · confidence {cause.confidence}</span>
          <p>{cause.explanation}</p>
          {cause.evidenceItems.slice(0, 2).map((item) => (
            <small key={item.id}>Proof: {item.observedValue} vs {item.baselineValue}. Delta: {item.delta}.</small>
          ))}
        </div>
      ))}
    </div>
  );
}

function ActionList({ actions }: { actions: RecommendedAction[] }) {
  if (actions.length === 0) {
    return <div className="empty">No recommended actions with proof are available.</div>;
  }
  return (
    <div className="reference-list">
      {actions.map((action) => (
        <details className="token-waste-action" key={action.id}>
          <summary>
            <span>{action.title}</span>
            <small>{formatNumber(action.impactEstimate.estimatedTokenSaving)} tokens · {action.confidence}</small>
          </summary>
          <p>{action.description}</p>
          <div className="panel-meta"><span>Effort {action.effort}</span><span>Risk {action.risk}</span><span>{action.verification}</span></div>
          <pre className="prompt-output">{action.afterExample}</pre>
        </details>
      ))}
    </div>
  );
}

function CauseTable({ causes }: { causes: TopWasteCause[] }) {
  if (causes.length === 0) {
    return <div className="empty">No top causes are available.</div>;
  }
  return (
    <div className="table token-waste-cause-table">
      <div className="row header"><span>Category</span><span>Sessions</span><span>Tokens</span><span>Cost</span><span>Fix</span></div>
      {causes.map((cause) => (
        <div className="row" key={cause.type}>
          <span>{pretty(cause.type)}</span>
          <span>{cause.sessionCount}</span>
          <span>{formatNumber(cause.estimatedWasteTokens)}</span>
          <span>{currency(cause.estimatedCostImpact)}</span>
          <span>{cause.recommendedFix}</span>
        </div>
      ))}
    </div>
  );
}

function WarningList({ warnings }: { warnings: string[] }) {
  if (warnings.length === 0) {
    return null;
  }
  return <div className="context-warning-list">{warnings.map((warning) => <span key={warning}>{warning}</span>)}</div>;
}

function label(tab: Tab) {
  return {
    overview: 'Overview',
    session: 'Session Report',
    instruction: 'Instruction Analyzer',
    causes: 'Top Causes',
    export: 'Export',
  }[tab];
}

function subtitle(tab: Tab) {
  return {
    overview: 'Waste trend',
    session: 'Proof by session',
    instruction: 'Prompt-only',
    causes: 'Aggregate',
    export: 'Markdown',
  }[tab];
}

function pretty(value: string) {
  return value.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function formatNumber(value: number) {
  return new Intl.NumberFormat().format(Math.round(value));
}

function currency(value: number) {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD', maximumFractionDigits: 2 }).format(value);
}

function percent(value: number) {
  return `${Math.round(value * 1000) / 10}%`;
}
