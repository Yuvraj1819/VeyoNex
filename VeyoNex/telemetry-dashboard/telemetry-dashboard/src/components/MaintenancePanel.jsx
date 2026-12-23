const URGENCY_LABELS = {
  LOW: "LOW",
  MEDIUM: "MEDIUM",
  HIGH: "HIGH",
  CRITICAL: "CRITICAL"
};

function getUrgencyKey(item) {
  const raw = (item?.urgency || "").toUpperCase();
  if (URGENCY_LABELS[raw]) {
    return raw.toLowerCase();
  }

  const fallbackText = (
    `${item?.reason || ""} ${item?.recommendation || ""}`
  ).toUpperCase();

  if (fallbackText.includes("CRITICAL") || fallbackText.includes("URGENT")) {
    return "critical";
  }

  if (fallbackText.includes("HIGH")) {
    return "high";
  }

  if (fallbackText.includes("WARNING") || fallbackText.includes("SOON")) {
    return "medium";
  }

  return "low";
}

function getSourceMeta(source) {
  const normalized = (source || "").toUpperCase();
  if (normalized === "AI_PREDICTIVE" || normalized === "GEMINI_AI") {
    return { key: "ai", label: "AI Suggestion" };
  }
  if (normalized === "RULE_BASED" || normalized === "FALLBACK_RULE") {
    return { key: "rule", label: "Instant Safety Alert" };
  }
  return null;
}

function formatConfidence(value) {
  if (value === null || value === undefined || value === "") {
    return null;
  }
  const numeric = Number(value);
  if (!Number.isFinite(numeric)) {
    return null;
  }
  const pct = numeric <= 1 ? Math.round(numeric * 100) : Math.round(numeric);
  return `${Math.max(0, Math.min(100, pct))}%`;
}

function formatTimestamp(value) {
  if (!value) {
    return "";
  }

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return "";
  }

  return date.toLocaleString();
}

export default function MaintenancePanel({
  recommendations = [],
  onAnalyze,
  analyzing = false,
  analyzeError = ""
}) {
  const sortedRecommendations = [...recommendations].sort((a, b) => {
    const aTime = a.createdAt ? new Date(a.createdAt).getTime() : 0;
    const bTime = b.createdAt ? new Date(b.createdAt).getTime() : 0;
    if (bTime !== aTime) {
      return bTime - aTime;
    }
    return (Number(b.id) || 0) - (Number(a.id) || 0);
  });

  return (
    <div className="card maintenance-panel">
      <div className="maintenance-panel-header">
        <div>
          <h3>Hybrid Maintenance Advisory</h3>
          <p className="maintenance-subtitle">
            Instant rule-based safety alerts &amp; AI-powered predictive suggestions (advisory only)
          </p>
        </div>

        {onAnalyze && (
          <button
            type="button"
            className="ai-analyze-button"
            onClick={onAnalyze}
            disabled={analyzing}
          >
            {analyzing ? "Analyzing..." : "Run AI Analysis"}
          </button>
        )}
      </div>

      {analyzeError && (
        <div className="maintenance-error">
          {analyzeError}
        </div>
      )}

      {sortedRecommendations.length === 0 ? (
        <p className="maintenance-empty">
          No maintenance alerts or AI suggestions yet.
        </p>
      ) : (
        <div className="maintenance-list">
          {sortedRecommendations.map((item, index) => {
            const urgencyKey = getUrgencyKey(item);
            const urgencyLabel = item.urgency
              ? item.urgency.toUpperCase()
              : urgencyKey.toUpperCase();
            const sourceMeta = getSourceMeta(item.source);
            const component = item.component || item.recommendation || "Vehicle Check";
            const predictedIssue =
              item.predictedIssue || item.reason || "No diagnostic details provided.";
            const recommendedAction =
              item.recommendedAction || item.recommendation || "Schedule inspection.";
            const timeframe = item.estimatedTimeframe || "Not specified";
            const confidence = formatConfidence(item.confidence);
            const timestamp = formatTimestamp(item.createdAt);

            return (
              <article
                key={item.id ?? `${item.vehicleId}-${item.createdAt}-${index}`}
                className={`maintenance-item urgency-${urgencyKey} source-${sourceMeta?.key || "unknown"}`}
              >
                <div className="maintenance-item-top">
                  <div className="maintenance-badges">
                    <span className={`urgency-badge ${urgencyKey}`}>
                      {urgencyLabel}
                    </span>

                    {sourceMeta && (
                      <span className={`source-badge ${sourceMeta.key}`}>
                        {sourceMeta.label}
                      </span>
                    )}

                    {confidence && (
                      <span className="confidence-badge">
                        {confidence} confidence
                      </span>
                    )}
                  </div>

                  {timestamp && (
                    <span className="maintenance-timestamp">
                      {timestamp}
                    </span>
                  )}
                </div>

                <h4 className="maintenance-component">
                  {component}
                </h4>

                <div className="maintenance-fields">
                  <div className="maintenance-field">
                    <span className="maintenance-field-label">Predicted Issue</span>
                    <p>{predictedIssue}</p>
                  </div>

                  <div className="maintenance-field">
                    <span className="maintenance-field-label">Recommended Action</span>
                    <p>{recommendedAction}</p>
                  </div>

                  <div className="maintenance-field maintenance-timeframe">
                    <span className="maintenance-field-label">Estimated Timeframe</span>
                    <p>{timeframe}</p>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
