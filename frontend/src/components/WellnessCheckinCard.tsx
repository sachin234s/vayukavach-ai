import { getUiText } from '../i18n';
import { Language, WellnessCheckin } from '../types';

interface Props {
  recentCheckins: WellnessCheckin[];
  lang: Language;
  busyAction: boolean;
  onCheckin: (mood: 'FRESH' | 'MILD_IRRITATION' | 'BREATHLESS') => void;
}

/**
 * 1-tap respiratory wellness check-in widget that dynamically re-prompts Gemini upon symptoms.
 */
export function WellnessCheckinCard({ recentCheckins, lang, busyAction, onCheckin }: Props) {
  const ui = getUiText(lang);
  const options = [
    { mood: 'FRESH', emoji: '😊', label: ui.fresh },
    { mood: 'MILD_IRRITATION', emoji: '😐', label: ui.mildIrritation },
    { mood: 'BREATHLESS', emoji: '😷', label: ui.breathless }
  ] as const;

  return (
    <div className="glass-card rounded-3xl p-5 space-y-3">
      <div className="flex items-center justify-between">
        <h2 className="text-sm font-bold">{ui.wellnessTitle}</h2>
        {recentCheckins[0] && (
          <span className="text-xs text-slate-400">
            Last: {recentCheckins[0].mood.replace('_', ' ')}
          </span>
        )}
      </div>

      <div className="grid grid-cols-3 gap-2.5">
        {options.map((item) => (
          <button
            type="button"
            key={item.mood}
            disabled={busyAction}
            onClick={() => onCheckin(item.mood)}
            className="min-h-[56px] p-3 rounded-2xl bg-white/5 hover:bg-white/15 border border-white/10 flex flex-col items-center justify-center gap-1 transition"
          >
            <span className="text-2xl">{item.emoji}</span>
            <span className="text-xs font-semibold text-slate-200">{item.label}</span>
          </button>
        ))}
      </div>
    </div>
  );
}
