import { FormEvent, useCallback, useEffect, useState } from "react";
import { apiErrorMessage } from "./api";

type Hello = {
  message: string;
  service: string;
  status: string;
  version: string;
};

type SystemStatus = {
  status: string;
  database: string;
};

type Widget = {
  id: number;
  name: string;
  createdAt: string;
};

export default function App() {
  const [hello, setHello] = useState<Hello | null>(null);
  const [health, setHealth] = useState<SystemStatus | null>(null);
  const [widgets, setWidgets] = useState<Widget[]>([]);
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const refresh = useCallback(async () => {
    setError("");
    try {
      const [helloResponse, healthResponse, widgetResponse] = await Promise.all([
        fetch("/api/hello"),
        fetch("/api/status"),
        fetch("/api/widgets")
      ]);

      if (!helloResponse.ok || !healthResponse.ok || !widgetResponse.ok) {
        throw new Error("One or more walking-skeleton checks failed.");
      }

      setHello(await helloResponse.json());
      setHealth(await healthResponse.json());
      setWidgets(await widgetResponse.json());
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load application status.");
    }
  }, []);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  async function createWidget(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!name.trim()) return;

    setSaving(true);
    setError("");

    try {
      const response = await fetch("/api/widgets", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: name.trim() })
      });

      if (!response.ok) {
        throw new Error(await apiErrorMessage(response));
      }

      setName("");
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to create widget.");
    } finally {
      setSaving(false);
    }
  }

  const dbStatus = health?.database ?? "UNKNOWN";

  return (
    <main className="shell">
      <header className="hero">
        <p className="eyebrow">PSI · Platform Custom</p>
        <h1>Walking Skeleton</h1>
        <p>
          One deployable slice proving React → Spring Boot → SQL persistence → health → Azure.
        </p>
      </header>

      <section className="status-grid" aria-label="System status">
        <article>
          <span>API</span>
          <strong>{hello?.status?.toUpperCase() ?? "CHECKING"}</strong>
          <small>{hello?.message ?? "Connecting…"}</small>
        </article>
        <article>
          <span>Application</span>
          <strong>{health?.status ?? "CHECKING"}</strong>
          <small>{hello?.version ?? "Build version pending"}</small>
        </article>
        <article>
          <span>Database</span>
          <strong>{dbStatus}</strong>
          <small>Purpose-built DB connectivity check</small>
        </article>
      </section>

      <section className="panel">
        <div>
          <p className="eyebrow">Persistence proof</p>
          <h2>Create a widget</h2>
          <p>Submitting this form crosses the full UI/API/JPA/database path.</p>
        </div>

        <form onSubmit={createWidget}>
          <label htmlFor="widget-name">Widget name</label>
          <div className="form-row">
            <input
              id="widget-name"
              value={name}
              onChange={(event) => setName(event.target.value)}
              maxLength={120}
              placeholder="Walking Skeleton Widget"
            />
            <button disabled={saving || !name.trim()} type="submit">
              {saving ? "Saving…" : "Create"}
            </button>
          </div>
        </form>

        {error && <p className="error" role="alert">{error}</p>}

        <div className="widget-list">
          {widgets.length === 0 ? (
            <p>No widgets yet. Create one to prove persistence.</p>
          ) : (
            widgets.map((widget) => (
              <article key={widget.id}>
                <strong>{widget.name}</strong>
                <span>#{widget.id} · {new Date(widget.createdAt).toLocaleString()}</span>
              </article>
            ))
          )}
        </div>
      </section>
    </main>
  );
}
