import { Compass, Droplets, MapPin, Sunrise, Sunset, Wind } from 'lucide-react';
import { translateWeatherCondition } from '../i18n';
import { Language, WeatherInfo } from '../types';
import { renderWeatherIcon } from '../utils/uiHelpers';

interface Props {
  weather: WeatherInfo;
  resolvedLocationLabel: string;
  usingLiveGps: boolean;
  lang: Language;
}

/**
 * Glossy atmospheric bar showing real-time temperature, humidity, wind vector, visibility, and inversion risk.
 */
export function WeatherHeader({ weather, resolvedLocationLabel, usingLiveGps, lang }: Props) {
  const inversionClass =
    weather.inversionRisk === 'HIGH'
      ? 'bg-rose-500/20 border-rose-400/40 text-rose-200'
      : weather.inversionRisk === 'MODERATE'
        ? 'bg-amber-500/20 border-amber-400/40 text-amber-200'
        : 'bg-emerald-500/20 border-emerald-400/40 text-emerald-200';

  return (
    <div className="rounded-3xl px-5 py-3.5 bg-gradient-to-r from-sky-500/15 via-white/10 to-indigo-500/15 backdrop-blur-2xl border border-white/20 shadow-[inset_0_1px_1px_rgba(255,255,255,0.28),0_18px_40px_-24px_rgba(0,0,0,0.8)] flex flex-wrap items-center justify-between gap-4">
      <div className="flex items-center gap-3.5">
        <div className="w-12 h-12 rounded-2xl bg-white/10 border border-white/20 flex items-center justify-center shadow-inner">
          {renderWeatherIcon(weather.iconKey)}
        </div>
        <div>
          <div className="flex items-baseline gap-2.5">
            <span className="text-2xl sm:text-3xl font-extrabold tracking-tight text-white">
              {Math.round(weather.temperatureC)}°C
            </span>
            <span className="text-sm font-semibold text-sky-200">
              {translateWeatherCondition(weather.conditionEn, weather.conditionHi, lang)}
            </span>
            <span className="text-xs text-slate-300 hidden sm:inline">
              • Feels like {Math.round(weather.feelsLikeC)}°C
            </span>
          </div>
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-slate-300 mt-0.5">
            <span className="inline-flex items-center gap-1 font-medium text-white">
              <MapPin className="w-3.5 h-3.5 text-emerald-300" />
              {resolvedLocationLabel}
            </span>
            {usingLiveGps && (
              <span className="px-2 py-0.5 rounded-full bg-emerald-500/20 border border-emerald-400/30 text-emerald-200 text-[10px] font-bold">
                Live GPS • 300m Grid
              </span>
            )}
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-2 sm:gap-3 text-xs">
        <div className="px-3 py-1.5 rounded-2xl bg-white/10 border border-white/15 flex items-center gap-1.5">
          <Droplets className="w-3.5 h-3.5 text-sky-300" />
          <span className="text-slate-300">Humidity</span>
          <strong className="text-white">{weather.humidityPercent}%</strong>
        </div>
        <div className="px-3 py-1.5 rounded-2xl bg-white/10 border border-white/15 flex items-center gap-1.5">
          <Wind className="w-3.5 h-3.5 text-emerald-300" />
          <span className="text-slate-300">Wind</span>
          <strong className="text-white">
            {weather.windSpeedKmh} km/h {weather.windDirection}
          </strong>
        </div>
        <div className="px-3 py-1.5 rounded-2xl bg-white/10 border border-white/15 hidden md:flex items-center gap-1.5">
          <Compass className="w-3.5 h-3.5 text-amber-300" />
          <span className="text-slate-300">Visibility</span>
          <strong className="text-white">{weather.visibilityKm} km</strong>
        </div>
        <div className={`px-3 py-1.5 rounded-2xl border font-bold ${inversionClass}`}>
          Inversion: {weather.inversionRisk}
        </div>
        <div className="hidden xl:flex items-center gap-2 text-[11px] text-slate-300 pl-1">
          <span className="inline-flex items-center gap-1">
            <Sunrise className="w-3.5 h-3.5 text-amber-300" />
            {weather.sunriseIst}
          </span>
          <span className="inline-flex items-center gap-1">
            <Sunset className="w-3.5 h-3.5 text-orange-300" />
            {weather.sunsetIst}
          </span>
        </div>
      </div>
    </div>
  );
}
