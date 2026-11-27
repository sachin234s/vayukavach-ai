import { CalendarDays, History, Volume2 } from 'lucide-react';
import { getUiText, translateOutlook } from '../i18n';
import { DailyHistoryPoint, FutureOutlook, Language } from '../types';

interface Props {
  resolvedLocationLabel: string;
  pm25SavedTotalUg: number;
  history7d: DailyHistoryPoint[];
  futureOutlook3d: FutureOutlook[];
  targetAudienceLabel: string;
  lang: Language;
  onSpeak: (text: string) => void;
}

/**
 * Displays the 7-day CPCB NAQI exposure bar chart, daily triggers table, and 3-day proactive outlook.
 */
export function HistoryOutlookView({
  resolvedLocationLabel,
  pm25SavedTotalUg,
  history7d,
  futureOutlook3d,
  targetAudienceLabel,
  lang,
  onSpeak
}: Props) {
  const ui = getUiText(lang);

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
      <section className="lg:col-span-7 glass-card rounded-3xl p-5 sm:p-6 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <History className="w-5 h-5 text-sky-400" />
              {ui.historyTitle}
            </h2>
            <p className="text-xs text-slate-400">
              {resolvedLocationLabel} • CPCB NAQI daily average vs peak
            </p>
          </div>
          <span className="px-3 py-1 rounded-full bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs font-bold">
            7d Total Avoided: {pm25SavedTotalUg} µg PM2.5
          </span>
        </div>

        <div className="grid grid-cols-7 gap-2 sm:gap-3 pt-2">
          {history7d.map((day) => (
            <div
              key={day.dateLabel}
              className="flex flex-col items-center gap-2 p-2.5 rounded-2xl bg-white/5 border border-white/10"
            >
              <span className="text-[11px] font-bold text-slate-300">{day.dayName}</span>
              <span className="text-[10px] text-slate-400">{day.dateLabel}</span>

              <div className="w-full h-28 rounded-xl bg-slate-900 flex items-end p-1 overflow-hidden">
                <div
                  className="w-full rounded-lg transition-all"
                  style={{
                    height: `${Math.min(100, Math.max(18, (day.avgAqi / 485) * 100))}%`,
                    backgroundColor: day.colorHex
                  }}
                />
              </div>

              <span className="text-sm font-extrabold text-white">{day.avgAqi}</span>
              <span className="text-[10px] text-slate-400">Peak {day.peakAqi}</span>
              <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white/5 text-sky-200">
                {Math.round(day.tempAvgC)}°C
              </span>
              <span className="text-sm" title={`Mood: ${day.wellnessMood}`}>
                {day.wellnessMood === 'FRESH'
                  ? '😊'
                  : day.wellnessMood === 'BREATHLESS'
                    ? '😷'
                    : '😐'}
              </span>
            </div>
          ))}
        </div>

        <div className="space-y-2 pt-2">
          {history7d.map((day) => (
            <div
              key={`row-${day.dateLabel}`}
              className="px-3.5 py-2.5 rounded-2xl bg-white/5 border border-white/5 flex flex-wrap items-center justify-between gap-2 text-xs"
            >
              <div className="flex items-center gap-2.5">
                <span
                  className="w-2.5 h-2.5 rounded-full"
                  style={{ backgroundColor: day.colorHex }}
                />
                <strong className="text-white">
                  {day.dayName} ({day.dateLabel})
                </strong>
                <span className="text-slate-400">• {day.dominantTrigger}</span>
              </div>
              <div className="flex items-center gap-3">
                <span className="text-slate-300">PM2.5: {day.pm25Avg} µg/m³</span>
                <span className="text-emerald-300 font-semibold">Saved +{day.pm25SavedUg} µg</span>
              </div>
            </div>
          ))}
        </div>
      </section>

      <aside className="lg:col-span-5 glass-card rounded-3xl p-5 sm:p-6 space-y-4">
        <div>
          <h2 className="text-base font-bold text-white flex items-center gap-2">
            <CalendarDays className="w-5 h-5 text-emerald-400" />
            {ui.outlookTitle}
          </h2>
          <p className="text-xs text-slate-400">
            Proactive smog &amp; thermal inversion advisories tailored for {targetAudienceLabel}
          </p>
        </div>

        <div className="space-y-3.5">
          {futureOutlook3d.map((day) => {
            const outlook = translateOutlook(day, lang);
            return (
              <div
                key={day.dateLabel}
                className="p-4 rounded-2xl bg-white/5 border border-white/10 space-y-2.5"
              >
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <div className="text-sm font-bold text-white">
                      {day.dayLabel} • {day.dateLabel}
                    </div>
                    <div className="text-[11px] text-slate-400">{day.triggerReason}</div>
                  </div>
                  <div className="flex items-center gap-2">
                    <span
                      className="px-2.5 py-1 rounded-xl text-xs font-extrabold text-white"
                      style={{ backgroundColor: day.colorHex }}
                    >
                      AQI {day.projectedAqi}
                    </span>
                    <span className="px-2 py-1 rounded-xl bg-white/10 text-[11px] font-bold">
                      {day.trafficLight}
                    </span>
                  </div>
                </div>

                <div className="text-xs text-sky-200 bg-sky-500/10 border border-sky-400/20 rounded-xl px-3 py-1.5">
                  {outlook.weather}
                </div>

                <p className="text-xs text-slate-200 leading-relaxed">{outlook.rec}</p>

                <div className="flex items-center justify-between pt-1">
                  <span className="text-[11px] text-slate-400">
                    Model confidence: {day.confidencePercent}%
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      onSpeak(`${day.dayLabel}. Projected AQI ${day.projectedAqi}. ${outlook.rec}`)
                    }
                    className="min-h-[36px] px-3 rounded-xl bg-white/5 hover:bg-white/15 text-xs font-semibold flex items-center gap-1 text-sky-300"
                  >
                    <Volume2 className="w-3.5 h-3.5" />
                    {ui.listenBtn}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </aside>
    </div>
  );
}
