import { AlertTriangle } from 'lucide-react';
import { translateAlert } from '../i18n';
import { Language, SseAlertPayload } from '../types';

interface Props {
  alert: SseAlertPayload;
  lang: Language;
  onDismiss: () => void;
}

/**
 * Displays live Server-Sent Event alerts for moving smog interception and 7 PM inversion spikes.
 */
export function SseAlertBanner({ alert, lang, onDismiss }: Props) {
  const copy = translateAlert(alert, lang);

  return (
    <div
      role="alert"
      aria-live="assertive"
      className="rounded-2xl p-4 bg-gradient-to-r from-rose-600/30 via-orange-600/25 to-amber-500/20 border border-rose-400/40 flex flex-wrap items-center justify-between gap-3"
    >
      <div className="flex items-start gap-3">
        <AlertTriangle className="w-6 h-6 text-amber-300 shrink-0 mt-0.5" />
        <div>
          <div className="font-bold text-sm text-white">
            {copy.title} • {alert.grapStage.replace('_', ' ')}
          </div>
          <p className="text-xs text-slate-200 mt-0.5">{copy.msg}</p>
        </div>
      </div>
      <button
        type="button"
        onClick={onDismiss}
        className="min-h-[40px] px-3 rounded-xl bg-white/10 hover:bg-white/20 text-xs font-semibold"
      >
        Dismiss
      </button>
    </div>
  );
}
