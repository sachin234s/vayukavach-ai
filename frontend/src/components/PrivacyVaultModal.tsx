import React, { useState } from 'react';
import { Download, Eye, Lock, RefreshCw, ShieldCheck, Trash2, X } from 'lucide-react';
import { api } from '../api';
import { useEscapeKey } from '../hooks/useEscapeKey';

interface Props {
  open: boolean;
  onClose: () => void;
  locationTrackingEnabled: boolean;
  promptPreview: Record<string, unknown>;
  onPrivacyChanged: () => void;
}

export const PrivacyVaultModal: React.FC<Props> = ({
  open,
  onClose,
  locationTrackingEnabled,
  promptPreview,
  onPrivacyChanged
}) => {
  useEscapeKey(open, onClose);
  const [trackingOverride, setTrackingOverride] = useState<boolean | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [forgotten, setForgotten] = useState(false);
  const [busy, setBusy] = useState(false);

  const tracking = trackingOverride ?? locationTrackingEnabled;

  if (!open) return null;

  const toggleTracking = async () => {
    setBusy(true);
    try {
      const next = !tracking;
      await api.updatePrivacySettings(next);
      setTrackingOverride(next);
      setStatusMessage(
        next
          ? '300m Grid Telemetry enabled (raw GPS remains ephemeral in RAM only).'
          : 'Location tracking paused. Only city-level forecasts are used.'
      );
      onPrivacyChanged();
    } finally {
      setBusy(false);
    }
  };

  const handleExport = async () => {
    setBusy(true);
    try {
      const data = await api.exportPrivacyData();
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'vayukavach-dpdp-export.json';
      a.click();
      URL.revokeObjectURL(url);
      setStatusMessage('Exported DPDP household archive (JSON).');
    } finally {
      setBusy(false);
    }
  };

  const handleForget = async () => {
    setBusy(true);
    try {
      const res = await api.forgetFamilyData();
      setForgotten(true);
      setStatusMessage(res.message);
      onPrivacyChanged();
    } finally {
      setBusy(false);
    }
  };

  const handleRestoreDemo = async () => {
    setBusy(true);
    try {
      await api.restoreDemoFamily();
      setForgotten(false);
      setStatusMessage('Sharma Family Demo dataset restored.');
      onPrivacyChanged();
    } finally {
      setBusy(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="dpdp-vault-title"
      className="fixed inset-0 z-[1000] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
    >
      <div className="glass-card w-full max-w-2xl rounded-3xl p-6 max-h-[90vh] overflow-y-auto text-slate-100">
        <div className="flex items-center justify-between gap-4 pb-4 border-b border-white/10">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-2xl bg-emerald-500/15 text-emerald-400">
              <ShieldCheck className="w-6 h-6" />
            </div>
            <div>
              <h2 id="dpdp-vault-title" className="text-lg font-bold">
                DPDP Act Privacy &amp; Data Vault
              </h2>
              <p className="text-xs text-slate-400">
                AES-256-GCM Health Encryption • 300m Grid Fuzzing • Ephemeral RAM GPS
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close privacy vault"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-white/5 hover:bg-white/10"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-4 mt-5">
          {/* Location toggle */}
          <div className="flex items-center justify-between gap-4 p-4 rounded-2xl bg-white/5 border border-white/10">
            <div>
              <div className="font-semibold text-sm flex items-center gap-2">
                <Lock className="w-4 h-4 text-emerald-400" />
                300m Geohash Grid Telemetry
              </div>
              <p className="text-xs text-slate-400 mt-0.5">
                Raw GPS vectors stay in Caffeine RAM (5-min TTL) and are never saved to Postgres.
              </p>
            </div>
            <button
              type="button"
              disabled={busy}
              onClick={toggleTracking}
              className={`min-h-[48px] px-4 rounded-xl font-semibold text-sm transition ${
                tracking
                  ? 'bg-emerald-500 text-slate-950 hover:bg-emerald-400'
                  : 'bg-slate-700 text-slate-200 hover:bg-slate-600'
              }`}
            >
              {tracking ? 'Enabled' : 'Paused'}
            </button>
          </div>

          {/* Live Anonymized GenAI Prompt Inspector */}
          <div className="p-4 rounded-2xl bg-slate-950/80 border border-white/10">
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-semibold uppercase tracking-wider text-sky-300 flex items-center gap-1.5">
                <Eye className="w-4 h-4" />
                Exact Anonymized JSON Sent to Gemini AI
              </span>
              <span className="text-[11px] px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300">
                Zero PII
              </span>
            </div>
            <pre className="text-xs text-slate-300 overflow-x-auto max-h-52 leading-relaxed">
              {JSON.stringify(promptPreview, null, 2)}
            </pre>
          </div>

          {statusMessage && (
            <div className="p-3 rounded-xl bg-sky-500/15 border border-sky-400/30 text-xs text-sky-200">
              {statusMessage}
            </div>
          )}

          {/* Export & Hard Delete */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2">
            <button
              disabled={busy}
              onClick={handleExport}
              className="min-h-[48px] flex items-center justify-center gap-2 rounded-2xl bg-white/10 hover:bg-white/15 font-semibold text-sm px-4"
            >
              <Download className="w-4 h-4" />
              Export Family Data (JSON)
            </button>

            {!forgotten ? (
              <button
                disabled={busy}
                onClick={handleForget}
                className="min-h-[48px] flex items-center justify-center gap-2 rounded-2xl bg-rose-600/90 hover:bg-rose-500 text-white font-semibold text-sm px-4"
              >
                <Trash2 className="w-4 h-4" />
                Forget My Family Data
              </button>
            ) : (
              <button
                disabled={busy}
                onClick={handleRestoreDemo}
                className="min-h-[48px] flex items-center justify-center gap-2 rounded-2xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold text-sm px-4"
              >
                <RefreshCw className="w-4 h-4" />
                Restore Sharma Demo Family
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
