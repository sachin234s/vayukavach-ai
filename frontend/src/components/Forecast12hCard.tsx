import { getUiText } from '../i18n';
import { HourlyForecast, Language } from '../types';
import { trafficBadgeClass } from '../utils/uiHelpers';

interface Props {
  forecast12h: HourlyForecast[];
  seniorMode: boolean;
  lang: Language;
}

/**
 * 12-hour IST boundary-layer forecast rendered either as AQI bars or Senior GO / WAIT / AVOID traffic pills.
 */
export function Forecast12hCard({ forecast12h, seniorMode, lang }: Props) {
  const ui = getUiText(lang);

  return (
    <div className="glass-card rounded-3xl p-5">
      <div className="flex items-center justify-between mb-3">
        <h2 className="text-sm font-bold text-slate-200">
          {seniorMode ? ui.forecastSeniorTitle : ui.forecast12hTitle}
        </h2>
        <span className="text-xs text-slate-400">IST</span>
      </div>

      <div className="grid grid-cols-4 sm:grid-cols-6 md:grid-cols-12 gap-2">
        {forecast12h.map((slot) => (
          <div
            key={slot.hourLabel}
            title={`${slot.hourLabel}: AQI ${slot.predictedAqi} (${slot.triggerNote})`}
            className="flex flex-col items-center gap-1.5 p-2 rounded-2xl bg-white/5 border border-white/5"
          >
            <span className="text-[11px] text-slate-400 font-medium">{slot.hourLabel}</span>
            {seniorMode ? (
              <span
                className={`px-2 py-1 rounded-lg text-[11px] font-extrabold border ${trafficBadgeClass(slot.trafficLight)}`}
              >
                {slot.trafficLight}
              </span>
            ) : (
              <>
                <div className="w-full h-12 rounded-lg bg-slate-900 flex items-end overflow-hidden p-0.5">
                  <div
                    className="w-full rounded-md transition-all"
                    style={{
                      height: `${Math.min(100, Math.max(18, (slot.predictedAqi / 480) * 100))}%`,
                      backgroundColor: slot.colorHex
                    }}
                  />
                </div>
                <span className="text-xs font-bold text-white">{slot.predictedAqi}</span>
              </>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
