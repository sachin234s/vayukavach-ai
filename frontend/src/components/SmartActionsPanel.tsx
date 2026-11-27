import { Check, RefreshCw, Sparkles, Volume2 } from 'lucide-react';
import { getUiText, translateAction } from '../i18n';
import { ActionItem, Language } from '../types';

interface Props {
  actions: ActionItem[];
  aiEngineMode: string;
  pm25SavedTotalUg: number;
  co2SavedTotalG: number;
  lang: Language;
  busyAction: boolean;
  onRefresh: () => void;
  onToggleDone: (id: number, status: string) => void;
  onSpeak: (text: string) => void;
}

/**
 * Renders Gemini-generated bilingual Smart Actions alongside cumulative household PM2.5 and CO2 savings.
 */
export function SmartActionsPanel({
  actions,
  aiEngineMode,
  pm25SavedTotalUg,
  co2SavedTotalG,
  lang,
  busyAction,
  onRefresh,
  onToggleDone,
  onSpeak
}: Props) {
  const ui = getUiText(lang);

  return (
    <div className="glass-card rounded-3xl p-5 space-y-4">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Sparkles className="w-5 h-5 text-sky-400" />
          <h2 className="text-base font-bold">{ui.top3Actions}</h2>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-[11px] px-2.5 py-1 rounded-full bg-sky-500/15 text-sky-300 border border-sky-500/30 font-semibold">
            {aiEngineMode === 'GEMINI_LIVE' ? 'Gemini Live' : 'Smart Rule Engine'}
          </span>
          <button
            type="button"
            disabled={busyAction}
            onClick={onRefresh}
            title="Refresh AI recommendations"
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bg-white/5 hover:bg-white/10"
          >
            <RefreshCw className={`w-4 h-4 ${busyAction ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <div className="p-3.5 rounded-2xl bg-emerald-500/10 border border-emerald-500/25">
          <div className="text-xs text-emerald-300 font-medium">{ui.pm25Saved}</div>
          <div className="text-2xl font-extrabold text-white mt-0.5">
            {pm25SavedTotalUg} <span className="text-xs font-semibold text-emerald-300">µg</span>
          </div>
        </div>
        <div className="p-3.5 rounded-2xl bg-sky-500/10 border border-sky-500/25">
          <div className="text-xs text-sky-300 font-medium">{ui.co2Saved}</div>
          <div className="text-2xl font-extrabold text-white mt-0.5">
            {(co2SavedTotalG / 1000).toFixed(2)}{' '}
            <span className="text-xs font-semibold text-sky-300">kg</span>
          </div>
        </div>
      </div>

      <div className="space-y-3">
        {actions.map((action) => {
          const done = action.status === 'COMPLETED';
          const localized = translateAction(action, lang);
          return (
            <div
              key={action.id}
              className={`p-4 rounded-2xl border transition ${
                done
                  ? 'bg-emerald-500/10 border-emerald-500/30 opacity-80'
                  : 'bg-white/5 border-white/10 hover:border-white/20'
              }`}
            >
              <div className="flex items-start justify-between gap-3">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-[11px] px-2 py-0.5 rounded-full bg-white/10 text-slate-200 font-bold">
                      {action.personaType}
                    </span>
                    <span className="text-[11px] text-emerald-300 font-semibold">
                      +{Math.round(action.estimatedPm25SavedUg)} µg saved
                    </span>
                  </div>
                  <h3 className={`font-bold text-sm text-white ${done ? 'line-through' : ''}`}>
                    {localized.title}
                  </h3>
                  <p className="text-xs text-slate-300 leading-relaxed">{localized.desc}</p>
                </div>

                <div className="flex flex-col gap-2 shrink-0">
                  <button
                    type="button"
                    disabled={busyAction}
                    onClick={() => onToggleDone(action.id, action.status)}
                    className={`min-h-[48px] px-3.5 rounded-2xl text-xs font-bold flex items-center gap-1.5 transition ${
                      done
                        ? 'bg-emerald-500 text-slate-950'
                        : 'bg-white text-slate-950 hover:bg-emerald-300'
                    }`}
                  >
                    <Check className="w-4 h-4" />
                    {ui.doneBtn}
                  </button>

                  <button
                    type="button"
                    onClick={() => onSpeak(`${localized.title}. ${localized.desc}`)}
                    aria-label="Read remedy aloud"
                    className="min-h-[40px] px-3 rounded-xl bg-white/5 hover:bg-white/15 text-xs font-semibold flex items-center justify-center gap-1 text-slate-300"
                  >
                    <Volume2 className="w-4 h-4 text-sky-300" />
                    {ui.listenBtn}
                  </button>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
