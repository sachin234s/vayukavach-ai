import { useEffect, useRef } from 'react';
import { Eye, LocateFixed, LogIn, LogOut, Search, ShieldCheck } from 'lucide-react';
import { SUPPORTED_LANGUAGES, getUiText } from '../i18n';
import { CityPreset, Language, LocationSearchResult } from '../types';

interface Props {
  isDemoMode: boolean;
  familyName: string;
  homeGridId: string;
  city: string;
  cities: CityPreset[];
  seniorMode: boolean;
  lang: Language;
  isLoggedIn: boolean;
  searchQuery: string;
  searchResults: LocationSearchResult[];
  searchOpen: boolean;
  onCloseSearch: () => void;
  onSearchFocus: () => void;
  onSearchChange: (q: string) => void;
  onSelectSearchResult: (loc: LocationSearchResult) => void;
  onRequestGps: () => void;
  onSelectCity: (cityKey: string) => void;
  onToggleSenior: () => void;
  onChangeLang: (lang: Language) => void;
  onOpenPrivacy: () => void;
  onOpenAuth: () => void;
  onSignOut: () => void;
}

/**
 * Top control bar with locality search, Indian city presets, Senior Easy View toggle,
 * 6-language switcher, DPDP Privacy Vault trigger, and optional JWT sign-in.
 */
export function NavbarHeader({
  isDemoMode,
  familyName,
  homeGridId,
  city,
  cities,
  seniorMode,
  lang,
  isLoggedIn,
  searchQuery,
  searchResults,
  searchOpen,
  onCloseSearch,
  onSearchFocus,
  onSearchChange,
  onSelectSearchResult,
  onRequestGps,
  onSelectCity,
  onToggleSenior,
  onChangeLang,
  onOpenPrivacy,
  onOpenAuth,
  onSignOut
}: Props) {
  const ui = getUiText(lang);
  const searchWrapperRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!searchOpen) return;
    const handler = (e: MouseEvent) => {
      if (searchWrapperRef.current && !searchWrapperRef.current.contains(e.target as Node)) {
        onCloseSearch();
      }
    };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, [searchOpen, onCloseSearch]);

  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div className="flex flex-wrap items-center gap-3 flex-1 min-w-[260px]">
        <div className="flex items-center gap-2.5">
          <div className="w-10 h-10 rounded-2xl bg-gradient-to-br from-emerald-400 to-sky-500 flex items-center justify-center text-slate-950 font-extrabold text-base shadow-lg">
            VK
          </div>
          <div>
            <h1 className="font-bold text-base tracking-tight leading-none">VayuKavach AI</h1>
            <p className="text-[11px] text-slate-400 mt-1">
              {isDemoMode ? 'Sharma Demo' : familyName} • Grid {homeGridId}
            </p>
          </div>
        </div>

        <div ref={searchWrapperRef} className="relative flex-1 min-w-[210px] max-w-sm">
          <div className="flex items-center bg-slate-900/90 border border-white/15 rounded-2xl px-3 min-h-[46px] gap-2">
            <Search className="w-4 h-4 text-slate-400 shrink-0" />
            <input
              value={searchQuery}
              onFocus={onSearchFocus}
              onChange={(e) => onSearchChange(e.target.value)}
              placeholder={ui.searchPlaceholder}
              aria-label="Search city or locality"
              aria-expanded={searchOpen}
              className="w-full bg-transparent text-xs sm:text-sm text-white placeholder:text-slate-400 focus:outline-none"
            />
            <button
              type="button"
              onClick={onRequestGps}
              aria-label="Use my current GPS location"
              title="Use my current GPS location"
              className="p-1.5 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/30 text-emerald-300 shrink-0"
            >
              <LocateFixed className="w-4 h-4" />
            </button>
          </div>

          {searchOpen && searchResults.length > 0 && (
            <div className="absolute left-0 right-0 mt-2 z-[950] rounded-2xl bg-slate-950/95 border border-white/15 shadow-2xl overflow-hidden backdrop-blur-xl">
              {searchResults.map((loc, idx) => (
                <button
                  key={`${loc.label}-${idx}`}
                  type="button"
                  onClick={() => onSelectSearchResult(loc)}
                  className="w-full text-left px-4 py-2.5 hover:bg-white/10 flex items-center justify-between gap-2 border-b border-white/5 last:border-b-0"
                >
                  <div>
                    <div className="text-xs font-bold text-white">{loc.label}</div>
                    <div className="text-[11px] text-slate-400">{loc.subLabel}</div>
                  </div>
                  {loc.estimatedAqi != null && (
                    <span className="text-xs font-bold px-2 py-0.5 rounded-lg bg-white/10 text-amber-300">
                      AQI {loc.estimatedAqi}
                    </span>
                  )}
                </button>
              ))}
            </div>
          )}
        </div>

        <select
          aria-label="Select Indian City Preset"
          value={city}
          onChange={(e) => onSelectCity(e.target.value)}
          className="min-h-[46px] px-3 rounded-2xl bg-slate-900/90 border border-white/15 text-xs sm:text-sm font-semibold text-white"
        >
          {cities.map((c) => (
            <option key={c.key} value={c.key}>
              {c.name} ({c.zoneLabel}) • {c.currentAqi}
            </option>
          ))}
        </select>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={onToggleSenior}
          className={`min-h-[44px] px-3.5 rounded-2xl text-xs font-bold flex items-center gap-1.5 border transition ${
            seniorMode
              ? 'bg-amber-400 text-slate-950 border-amber-300'
              : 'bg-white/5 text-slate-200 border-white/10 hover:bg-white/10'
          }`}
        >
          <Eye className="w-4 h-4" />
          {seniorMode ? ui.easyViewOn : ui.seniorView}
        </button>

        <select
          aria-label="Select Language"
          value={lang}
          onChange={(e) => onChangeLang(e.target.value as Language)}
          className="min-h-[44px] px-3 rounded-2xl bg-slate-900/90 hover:bg-slate-800 border border-white/15 text-xs font-bold text-white"
        >
          {SUPPORTED_LANGUAGES.map((opt) => (
            <option key={opt.code} value={opt.code}>
              {opt.shortLabel} • {opt.nativeName}
            </option>
          ))}
        </select>

        <button
          type="button"
          onClick={onOpenPrivacy}
          className="min-h-[44px] px-3.5 rounded-2xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/30 text-emerald-300 text-xs font-bold flex items-center gap-1.5"
        >
          <ShieldCheck className="w-4 h-4" />
          DPDP Vault
        </button>

        {isLoggedIn ? (
          <button
            type="button"
            onClick={onSignOut}
            className="min-h-[44px] px-3 rounded-2xl bg-white/5 hover:bg-white/10 border border-white/10 text-xs font-semibold flex items-center gap-1.5"
          >
            <LogOut className="w-4 h-4" />
            Demo Mode
          </button>
        ) : (
          <button
            type="button"
            onClick={onOpenAuth}
            className="min-h-[44px] px-3.5 rounded-2xl bg-sky-500/20 hover:bg-sky-500/30 border border-sky-400/30 text-sky-200 text-xs font-bold flex items-center gap-1.5"
          >
            <LogIn className="w-4 h-4" />
            Sign In
          </button>
        )}
      </div>
    </div>
  );
}
