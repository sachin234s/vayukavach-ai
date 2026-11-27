import { Clock } from 'lucide-react';
import { translateCpcb } from '../i18n';
import { CpcbStatus, Language, Pollutants } from '../types';
import { buildPollutantMetrics } from '../utils/uiHelpers';

interface Props {
  status: CpcbStatus;
  pollutants: Pollutants;
  lang: Language;
}

/**
 * 3-second glanceability hero card highlighting CPCB NAQI score, CAQM GRAP stage,
 * safest outdoor window, and the 6 regulated pollutant concentrations.
 */
export function HeroAqiCard({ status, pollutants, lang }: Props) {
  const cpcb = translateCpcb(status, lang);
  const metrics = buildPollutantMetrics(pollutants);

  return (
    <div className="glass-card rounded-3xl p-5 sm:p-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-5">
        <div className="flex items-center gap-5">
          <div
            className="w-28 h-28 rounded-full flex flex-col items-center justify-center shrink-0 border-4 shadow-xl"
            style={{
              borderColor: status.colorHex,
              background: `radial-gradient(circle, ${status.colorHex}33, rgba(15,23,42,0.9))`
            }}
          >
            <span className="text-3xl font-extrabold tracking-tight text-white">{status.aqi}</span>
            <span className="text-[11px] uppercase tracking-wider text-slate-300 font-semibold">
              CPCB AQI
            </span>
          </div>

          <div className="space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <span
                className="px-3 py-1 rounded-full text-xs font-extrabold uppercase tracking-wide"
                style={{ backgroundColor: status.colorHex, color: status.textColorHex }}
              >
                {cpcb.category}
              </span>
              {status.grapStage !== 'NORMAL' && (
                <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-amber-500/20 text-amber-300 border border-amber-400/30">
                  GRAP {status.grapStage.replace('STAGE_', 'Stage ')}
                </span>
              )}
            </div>

            <p className="text-sm sm:text-base font-semibold text-white leading-snug max-w-md">
              {cpcb.verdict}
            </p>

            <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs font-semibold">
              <Clock className="w-4 h-4 shrink-0" />
              {cpcb.window}
            </div>
          </div>
        </div>
      </div>

      <div className="mt-5 pt-4 border-t border-white/10 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap gap-2">
          {metrics.map((metric) => (
            <span
              key={metric.label}
              className="px-2.5 py-1 rounded-xl bg-white/5 border border-white/10 text-xs text-slate-300"
            >
              <span className="text-slate-400 mr-1">{metric.label}</span>
              <strong className="text-white">{metric.value}</strong>
            </span>
          ))}
        </div>
        <span className="text-xs text-amber-200/90">{cpcb.grap}</span>
      </div>
    </div>
  );
}
