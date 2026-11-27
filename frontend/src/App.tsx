import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  CalendarDays,
  Check,
  Clock,
  Cloud,
  CloudFog,
  CloudSun,
  Compass,
  Droplets,
  Eye,
  Flame,
  History,
  LocateFixed,
  LogIn,
  LogOut,
  MapPin,
  Navigation,
  RefreshCw,
  Search,
  ShieldCheck,
  Sparkles,
  Sun,
  Sunrise,
  Sunset,
  TrainFront,
  UserPlus,
  Volume2,
  Wind
} from 'lucide-react';
import { api, getAuthToken, setAuthToken } from './api';
import { AuthModal } from './components/AuthModal';
import { FamilyModeModal } from './components/FamilyModeModal';
import { LeafletMap } from './components/LeafletMap';
import { PrivacyVaultModal } from './components/PrivacyVaultModal';
import {
  DashboardData,
  DashboardTab,
  FamilyMember,
  Language,
  LocationSearchResult,
  MemberUiPreferences,
  PersonaType,
  SseAlertPayload
} from './types';

function renderWeatherIcon(iconKey: string) {
  switch (iconKey) {
    case 'sun':
      return <Sun className="w-7 h-7 text-amber-300 drop-shadow" />;
    case 'fog':
    case 'haze':
      return <CloudFog className="w-7 h-7 text-amber-200 drop-shadow" />;
    case 'cloud':
      return <Cloud className="w-7 h-7 text-sky-200 drop-shadow" />;
    default:
      return <CloudSun className="w-7 h-7 text-sky-300 drop-shadow" />;
  }
}

export function App() {
  const [data, setData] = useState<DashboardData | null>(null);
  const [city, setCity] = useState<string>('DELHI');
  const [gpsCoords, setGpsCoords] = useState<{ lat: number; lon: number; label?: string } | null>(null);
  const [gpsAttempted, setGpsAttempted] = useState(false);

  // Family Mode & Per-Member UI State
  const [activeMemberId, setActiveMemberId] = useState<number | null>(null);
  const [persona, setPersona] = useState<PersonaType>('ALL');
  const [seniorMode, setSeniorMode] = useState(false);
  const [lang, setLang] = useState<Language>('en');
  const [activeTab, setActiveTab] = useState<DashboardTab>('live');
  const [commuteKm, setCommuteKm] = useState(10);
  const [compactMap, setCompactMap] = useState(false);

  // Location Search State
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<LocationSearchResult[]>([]);
  const [searchOpen, setSearchOpen] = useState(false);
  const searchWrapperRef = useRef<HTMLDivElement | null>(null);

  // Simulator & Modals
  const [inversionSpike, setInversionSpike] = useState(false);
  const [simulatingMove, setSimulatingMove] = useState(false);
  const [privacyOpen, setPrivacyOpen] = useState(false);
  const [authOpen, setAuthOpen] = useState(false);
  const [familyOpen, setFamilyOpen] = useState(false);
  const [liveAlert, setLiveAlert] = useState<SseAlertPayload | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busyAction, setBusyAction] = useState(false);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 4500);
  }, []);

  const requestCurrentGps = useCallback(
    (silent = false) => {
      if (!('geolocation' in navigator)) {
        setGpsAttempted(true);
        if (!silent) showToast('Browser geolocation not available — using city preset.');
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          setGpsCoords({
            lat: pos.coords.latitude,
            lon: pos.coords.longitude,
            label: 'Current GPS Location (~300m Grid)'
          });
          setGpsAttempted(true);
          if (!silent) showToast('Centered on your current GPS location (300m DPDP grid).');
        },
        () => {
          setGpsAttempted(true);
          if (!silent) showToast('GPS permission unavailable — using default Indian city.');
        },
        { enableHighAccuracy: false, timeout: 4000, maximumAge: 180000 }
      );
    },
    [showToast]
  );

  // Default to user GPS location on initial mount
  useEffect(() => {
    requestCurrentGps(true);
  }, [requestCurrentGps]);

  const loadDashboard = useCallback(
    async (
      targetCity: string | undefined,
      targetPersona: PersonaType,
      spike: boolean,
      coords: { lat: number; lon: number; label?: string } | null
    ) => {
      try {
        const res = await api.getDashboard({
          city: coords ? undefined : targetCity,
          persona: targetPersona,
          inversionSpike: spike,
          lat: coords?.lat ?? null,
          lon: coords?.lon ?? null,
          locationLabel: coords?.label ?? null
        });
        setData(res);
        if (coords) {
          setCity(res.cityKey);
        }
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Unable to reach VayuKavach API');
      } finally {
        setLoading(false);
      }
    },
    [showToast]
  );

  useEffect(() => {
    if (!gpsAttempted) return;
    loadDashboard(city, persona, inversionSpike, gpsCoords);
  }, [gpsAttempted, city, persona, inversionSpike, gpsCoords, loadDashboard]);

  // Apply Senior / Easy View +25% root font scaling
  useEffect(() => {
    document.documentElement.classList.toggle('senior-view', seniorMode);
  }, [seniorMode]);

  // Close search dropdown on outside click
  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (searchWrapperRef.current && !searchWrapperRef.current.contains(e.target as Node)) {
        setSearchOpen(false);
      }
    };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, []);

  // Debounced location search
  useEffect(() => {
    if (!searchOpen) return;
    const timer = setTimeout(async () => {
      try {
        const res = await api.searchLocations(searchQuery);
        setSearchResults(res);
      } catch {
        setSearchResults([]);
      }
    }, 220);
    return () => clearTimeout(timer);
  }, [searchQuery, searchOpen]);

  // Subscribe to Server-Sent Events (/api/v1/stream/alerts)
  useEffect(() => {
    const es = new EventSource(api.sseUrl);
    es.addEventListener('smog-alert', (event) => {
      try {
        const parsed = JSON.parse((event as MessageEvent).data) as SseAlertPayload;
        setLiveAlert(parsed);
      } catch {
        // ignore ping
      }
    });
    return () => es.close();
  }, []);

  // Persist per-member UI layout & state whenever changed while a member is active
  const persistMemberState = useCallback(
    async (memberId: number | null, overrides?: Partial<MemberUiPreferences>) => {
      if (memberId == null) return;
      const payload: MemberUiPreferences = {
        seniorMode: overrides?.seniorMode ?? seniorMode,
        lang: overrides?.lang ?? lang,
        activeTab: overrides?.activeTab ?? activeTab,
        commuteKm: overrides?.commuteKm ?? commuteKm,
        compactMap: overrides?.compactMap ?? compactMap,
        preferredCity: overrides?.preferredCity ?? city
      };
      localStorage.setItem(`vk_member_prefs_${memberId}`, JSON.stringify(payload));
      try {
        const updated = await api.updateMemberPreferences(memberId, payload);
        setData((prev) =>
          prev
            ? {
                ...prev,
                members: prev.members.map((m) => (m.id === updated.id ? updated : m))
              }
            : prev
        );
      } catch {
        // localStorage already preserves state
      }
    },
    [seniorMode, lang, activeTab, commuteKm, compactMap, city]
  );

  const handleSelectFamilyMember = (member: FamilyMember | null) => {
    if (!member) {
      setActiveMemberId(null);
      setPersona('ALL');
      setSeniorMode(false);
      setLang('en');
      setActiveTab('live');
      setCompactMap(false);
      showToast('Switched to Whole Family Overview.');
      return;
    }

    setActiveMemberId(member.id);
    setPersona(member.personaType);

    // Load saved layout state (localStorage cache or DB)
    let prefs = member.uiPreferences;
    try {
      const cached = localStorage.getItem(`vk_member_prefs_${member.id}`);
      if (cached) {
        prefs = { ...prefs, ...JSON.parse(cached) };
      }
    } catch {
      // fallback to server prefs
    }

    setSeniorMode(Boolean(prefs.seniorMode));
    setLang(prefs.lang === 'hi' ? 'hi' : 'en');
    setActiveTab(prefs.activeTab === 'history' ? 'history' : 'live');
    setCommuteKm(typeof prefs.commuteKm === 'number' ? prefs.commuteKm : 10);
    setCompactMap(Boolean(prefs.compactMap));
    if (prefs.preferredCity && !gpsCoords) {
      setCity(prefs.preferredCity);
    }
    showToast(`Loaded ${member.displayName}'s personalized UI layout & state.`);
  };

  const speakCard = (text: string) => {
    if (!('speechSynthesis' in window)) {
      showToast('Voice readout unavailable in this browser.');
      return;
    }
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = lang === 'hi' ? 'hi-IN' : 'en-IN';
    utter.rate = seniorMode ? 0.88 : 1.0;
    window.speechSynthesis.speak(utter);
  };

  const handleSimulateMove = async () => {
    if (!data) return;
    setBusyAction(true);
    setSimulatingMove(true);
    try {
      const res = await api.evaluateTelemetry({
        cityKey: data.cityKey,
        lat: data.activeLat - 0.004,
        lon: data.activeLon - 0.003,
        isMoving: true,
        speedKmh: 32,
        headingDeg: 45,
        simulateInversionSpike: false,
        focusPersona: persona
      });
      setLiveAlert({
        alertType: 'MOVING_INTERCEPTION',
        aqi: res.aqi,
        grapStage: res.grapStage,
        titleEn: res.alertTitleEn,
        titleHi: res.alertTitleHi,
        messageEn: res.alertMessageEn,
        messageHi: res.alertMessageHi,
        timestamp: new Date().toISOString()
      });
      await loadDashboard(city, persona, false, gpsCoords);
    } finally {
      setBusyAction(false);
    }
  };

  const handleSimulateInversion = async () => {
    if (!data) return;
    setBusyAction(true);
    setInversionSpike(true);
    try {
      const res = await api.evaluateTelemetry({
        cityKey: data.cityKey,
        lat: data.activeLat,
        lon: data.activeLon,
        isMoving: false,
        speedKmh: 0,
        headingDeg: 0,
        simulateInversionSpike: true,
        focusPersona: persona
      });
      setLiveAlert({
        alertType: 'INVERSION_SPIKE',
        aqi: res.aqi,
        grapStage: res.grapStage,
        titleEn: res.alertTitleEn,
        titleHi: res.alertTitleHi,
        messageEn: res.alertMessageEn,
        messageHi: res.alertMessageHi,
        timestamp: new Date().toISOString()
      });
      await loadDashboard(city, persona, true, gpsCoords);
    } finally {
      setBusyAction(false);
    }
  };

  const handleResetDemo = async () => {
    setBusyAction(true);
    setSimulatingMove(false);
    setInversionSpike(false);
    setLiveAlert(null);
    try {
      const res = await api.resetDemo(city);
      setData(res);
      showToast('Demo simulation reset to baseline.');
    } finally {
      setBusyAction(false);
    }
  };

  const handleToggleDone = async (id: number, currentStatus: string) => {
    setBusyAction(true);
    try {
      const nextStatus = currentStatus === 'COMPLETED' ? 'PENDING' : 'COMPLETED';
      const res = await api.updateActionStatus(id, nextStatus);
      showToast(lang === 'hi' ? res.aiAdaptationNoteHi : res.aiAdaptationNoteEn);
      await loadDashboard(city, persona, inversionSpike, gpsCoords);
    } finally {
      setBusyAction(false);
    }
  };

  const handleCheckin = async (mood: 'FRESH' | 'MILD_IRRITATION' | 'BREATHLESS') => {
    if (!data) return;
    setBusyAction(true);
    try {
      await api.recordWellness({
        memberId: activeMemberId ?? undefined,
        mood,
        aqiAtCheckin: data.status.aqi,
        notes: `Logged via quick check-in (${persona})`
      });
      showToast(
        mood === 'FRESH'
          ? 'Glad the household feels fresh! Impact logged.'
          : 'Symptoms noted — AI prioritized indoor respiratory shields.'
      );
      await loadDashboard(city, persona, inversionSpike, gpsCoords);
    } finally {
      setBusyAction(false);
    }
  };

  const handlePinHazard = async (lat: number, lon: number) => {
    setBusyAction(true);
    try {
      await api.createHazardPin({
        cityKey: data?.cityKey || city,
        lat,
        lon,
        triggerType: 'Open Garbage / Biomass Smoke',
        label: 'Reported Smoke Plume'
      });
      showToast('Community Hazard Pin added (auto-expires in 4 hours).');
      await loadDashboard(city, persona, inversionSpike, gpsCoords);
    } finally {
      setBusyAction(false);
    }
  };

  const handleFilterLog = async (equipmentId: number, resetReplaced: boolean) => {
    setBusyAction(true);
    try {
      await api.updateFilter({ equipmentId, addHours: resetReplaced ? 0 : 4, resetReplaced });
      await loadDashboard(city, persona, inversionSpike, gpsCoords);
    } finally {
      setBusyAction(false);
    }
  };

  if (loading || !data) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#0B0F17] text-slate-200">
        <div className="text-center space-y-3">
          <Wind className="w-10 h-10 text-emerald-400 animate-pulse mx-auto" />
          <p className="text-sm font-medium text-slate-400">Detecting location &amp; loading VayuKavach AI...</p>
        </div>
      </div>
    );
  }

  const isHi = lang === 'hi';
  const isLoggedIn = Boolean(getAuthToken());
  const scooterPm25Ug = Math.round(commuteKm * 7.8 * (data.status.aqi / 250));
  const metroPm25Ug = Math.round(scooterPm25Ug * 0.22);
  const metroCo2SavedG = Math.round(commuteKm * 92);
  const activeMember = data.members.find((m) => m.id === activeMemberId) || null;

  return (
    <div className="min-h-screen bg-[#0B0F17] text-slate-100 pb-24">
      <div
        className="pointer-events-none fixed inset-x-0 top-0 h-80 opacity-25 blur-3xl transition-colors duration-700"
        style={{ background: `radial-gradient(circle at 30% 0%, ${data.status.colorHex}, transparent 65%)` }}
      />

      <div className="relative max-w-[1440px] mx-auto px-4 sm:px-6 pt-4 space-y-4">
        {/* ==================== GLOSSY WEATHER & LOCATION HEADER ==================== */}
        <div className="rounded-3xl px-5 py-3.5 bg-gradient-to-r from-sky-500/15 via-white/10 to-indigo-500/15 backdrop-blur-2xl border border-white/20 shadow-[inset_0_1px_1px_rgba(255,255,255,0.28),0_18px_40px_-24px_rgba(0,0,0,0.8)] flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3.5">
            <div className="w-12 h-12 rounded-2xl bg-white/10 border border-white/20 flex items-center justify-center shadow-inner">
              {renderWeatherIcon(data.weather.iconKey)}
            </div>
            <div>
              <div className="flex items-baseline gap-2.5">
                <span className="text-2xl sm:text-3xl font-extrabold tracking-tight text-white">
                  {Math.round(data.weather.temperatureC)}°C
                </span>
                <span className="text-sm font-semibold text-sky-200">
                  {isHi ? data.weather.conditionHi : data.weather.conditionEn}
                </span>
                <span className="text-xs text-slate-300 hidden sm:inline">
                  • Feels like {Math.round(data.weather.feelsLikeC)}°C
                </span>
              </div>
              <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-slate-300 mt-0.5">
                <span className="inline-flex items-center gap-1 font-medium text-white">
                  <MapPin className="w-3.5 h-3.5 text-emerald-300" />
                  {data.resolvedLocationLabel}
                </span>
                {data.usingLiveGps && (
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
              <strong className="text-white">{data.weather.humidityPercent}%</strong>
            </div>
            <div className="px-3 py-1.5 rounded-2xl bg-white/10 border border-white/15 flex items-center gap-1.5">
              <Wind className="w-3.5 h-3.5 text-emerald-300" />
              <span className="text-slate-300">Wind</span>
              <strong className="text-white">
                {data.weather.windSpeedKmh} km/h {data.weather.windDirection}
              </strong>
            </div>
            <div className="px-3 py-1.5 rounded-2xl bg-white/10 border border-white/15 hidden md:flex items-center gap-1.5">
              <Compass className="w-3.5 h-3.5 text-amber-300" />
              <span className="text-slate-300">Visibility</span>
              <strong className="text-white">{data.weather.visibilityKm} km</strong>
            </div>
            <div
              className={`px-3 py-1.5 rounded-2xl border font-bold ${
                data.weather.inversionRisk === 'HIGH'
                  ? 'bg-rose-500/20 border-rose-400/40 text-rose-200'
                  : data.weather.inversionRisk === 'MODERATE'
                    ? 'bg-amber-500/20 border-amber-400/40 text-amber-200'
                    : 'bg-emerald-500/20 border-emerald-400/40 text-emerald-200'
              }`}
            >
              Inversion: {data.weather.inversionRisk}
            </div>
            <div className="hidden xl:flex items-center gap-2 text-[11px] text-slate-300 pl-1">
              <span className="inline-flex items-center gap-1">
                <Sunrise className="w-3.5 h-3.5 text-amber-300" />
                {data.weather.sunriseIst}
              </span>
              <span className="inline-flex items-center gap-1">
                <Sunset className="w-3.5 h-3.5 text-orange-300" />
                {data.weather.sunsetIst}
              </span>
            </div>
          </div>
        </div>

        {/* ==================== ZONE 1: NAVIGATION, LOCATION SEARCH & FAMILY MODE BAR ==================== */}
        <header className="glass-card rounded-3xl px-4 py-3 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-3">
            {/* Brand + Search Location + GPS */}
            <div className="flex flex-wrap items-center gap-3 flex-1 min-w-[260px]">
              <div className="flex items-center gap-2.5">
                <div className="w-10 h-10 rounded-2xl bg-gradient-to-br from-emerald-400 to-sky-500 flex items-center justify-center text-slate-950 font-extrabold text-base shadow-lg">
                  VK
                </div>
                <div>
                  <h1 className="font-bold text-base tracking-tight leading-none">VayuKavach AI</h1>
                  <p className="text-[11px] text-slate-400 mt-1">
                    {data.isDemoMode ? 'Sharma Demo' : data.familyName} • Grid {data.homeGridId}
                  </p>
                </div>
              </div>

              {/* Search Any Location Autocomplete */}
              <div ref={searchWrapperRef} className="relative flex-1 min-w-[210px] max-w-sm">
                <div className="flex items-center bg-slate-900/90 border border-white/15 rounded-2xl px-3 min-h-[46px] gap-2">
                  <Search className="w-4 h-4 text-slate-400 shrink-0" />
                  <input
                    value={searchQuery}
                    onFocus={() => setSearchOpen(true)}
                    onChange={(e) => {
                      setSearchQuery(e.target.value);
                      setSearchOpen(true);
                    }}
                    placeholder={isHi ? 'कोई भी शहर या इलाका खोजें...' : 'Search city or area (e.g. Dwarka, Indiranagar)...'}
                    className="w-full bg-transparent text-xs sm:text-sm text-white placeholder:text-slate-400 focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => requestCurrentGps(false)}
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
                        onClick={() => {
                          setGpsCoords({ lat: loc.lat, lon: loc.lon, label: loc.label });
                          setCity(loc.cityKey);
                          setSearchQuery(loc.label);
                          setSearchOpen(false);
                        }}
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

              {/* Quick City Preset Selector */}
              <select
                aria-label="Select Indian City Preset"
                value={city}
                onChange={(e) => {
                  const nextCity = e.target.value;
                  setGpsCoords(null);
                  setSearchQuery('');
                  setCity(nextCity);
                  setInversionSpike(false);
                  setSimulatingMove(false);
                  persistMemberState(activeMemberId, { preferredCity: nextCity });
                }}
                className="min-h-[46px] px-3 rounded-2xl bg-slate-900/90 border border-white/15 text-xs sm:text-sm font-semibold text-white"
              >
                {data.cities.map((c) => (
                  <option key={c.key} value={c.key}>
                    {c.name} ({c.zoneLabel}) • {c.currentAqi}
                  </option>
                ))}
              </select>
            </div>

            {/* Accessibility, Privacy & Account Controls */}
            <div className="flex flex-wrap items-center gap-2">
              <button
                onClick={() => {
                  const next = !seniorMode;
                  setSeniorMode(next);
                  persistMemberState(activeMemberId, { seniorMode: next });
                }}
                className={`min-h-[44px] px-3.5 rounded-2xl text-xs font-bold flex items-center gap-1.5 border transition ${
                  seniorMode
                    ? 'bg-amber-400 text-slate-950 border-amber-300'
                    : 'bg-white/5 text-slate-200 border-white/10 hover:bg-white/10'
                }`}
              >
                <Eye className="w-4 h-4" />
                {seniorMode ? 'Easy View ON' : 'Senior View'}
              </button>

              <button
                onClick={() => {
                  const next: Language = lang === 'en' ? 'hi' : 'en';
                  setLang(next);
                  persistMemberState(activeMemberId, { lang: next });
                }}
                className="min-h-[44px] px-3 rounded-2xl bg-white/5 hover:bg-white/10 border border-white/10 text-xs font-bold"
              >
                {lang === 'en' ? 'EN | हिं' : 'हिं | EN'}
              </button>

              <button
                onClick={() => setPrivacyOpen(true)}
                className="min-h-[44px] px-3.5 rounded-2xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/30 text-emerald-300 text-xs font-bold flex items-center gap-1.5"
              >
                <ShieldCheck className="w-4 h-4" />
                DPDP Vault
              </button>

              {isLoggedIn ? (
                <button
                  onClick={() => {
                    setAuthToken(null);
                    loadDashboard(city, persona, inversionSpike, gpsCoords);
                  }}
                  className="min-h-[44px] px-3 rounded-2xl bg-white/5 hover:bg-white/10 border border-white/10 text-xs font-semibold flex items-center gap-1.5"
                >
                  <LogOut className="w-4 h-4" />
                  Demo Mode
                </button>
              ) : (
                <button
                  onClick={() => setAuthOpen(true)}
                  className="min-h-[44px] px-3.5 rounded-2xl bg-sky-500/20 hover:bg-sky-500/30 border border-sky-400/30 text-sky-200 text-xs font-bold flex items-center gap-1.5"
                >
                  <LogIn className="w-4 h-4" />
                  Sign In
                </button>
              )}
            </div>
          </div>

          {/* Family Mode Member Switcher + Screen Tab Switcher */}
          <div className="pt-2.5 border-t border-white/10 flex flex-wrap items-center justify-between gap-3">
            {/* Family Mode Member Pills (Maintains per-member UI layout & state) */}
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400 mr-1">
                Family Mode:
              </span>
              <button
                onClick={() => handleSelectFamilyMember(null)}
                className={`min-h-[38px] px-3 rounded-xl text-xs font-bold transition ${
                  activeMemberId === null
                    ? 'bg-white text-slate-950 shadow'
                    : 'bg-white/5 text-slate-300 hover:bg-white/10'
                }`}
              >
                {isHi ? 'पूरा परिवार' : 'All Family'}
              </button>

              {data.members.map((m) => (
                <button
                  key={m.id}
                  onClick={() => handleSelectFamilyMember(m)}
                  className={`min-h-[38px] px-3 rounded-xl text-xs font-bold transition flex items-center gap-1.5 ${
                    activeMemberId === m.id
                      ? 'bg-sky-400 text-slate-950 shadow'
                      : 'bg-white/5 text-slate-300 hover:bg-white/10'
                  }`}
                >
                  <span>{m.displayName}</span>
                  <span className="text-[10px] opacity-75">
                    {m.uiPreferences.seniorMode ? '• Easy' : ''}
                  </span>
                </button>
              ))}

              <button
                onClick={() => setFamilyOpen(true)}
                className="min-h-[38px] px-3 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/30 text-emerald-300 text-xs font-bold flex items-center gap-1"
              >
                <UserPlus className="w-3.5 h-3.5" />
                Add / Manage
              </button>
            </div>

            {/* Live Shield vs 7-Day History & 3-Day Future Recommendations Tab */}
            <div className="flex items-center bg-slate-900/90 p-1 rounded-2xl border border-white/10">
              <button
                onClick={() => {
                  setActiveTab('live');
                  persistMemberState(activeMemberId, { activeTab: 'live' });
                }}
                className={`min-h-[38px] px-3.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition ${
                  activeTab === 'live' ? 'bg-white text-slate-950 shadow' : 'text-slate-300 hover:text-white'
                }`}
              >
                <Wind className="w-3.5 h-3.5" />
                {isHi ? 'लाइव सुरक्षा' : 'Live Air Shield'}
              </button>
              <button
                onClick={() => {
                  setActiveTab('history');
                  persistMemberState(activeMemberId, { activeTab: 'history' });
                }}
                className={`min-h-[38px] px-3.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition ${
                  activeTab === 'history' ? 'bg-white text-slate-950 shadow' : 'text-slate-300 hover:text-white'
                }`}
              >
                <History className="w-3.5 h-3.5" />
                {isHi ? '7-दिन इतिहास व 3-दिन सुझाव' : '7-Day History & 3-Day Outlook'}
              </button>
            </div>
          </div>
        </header>

        {/* Active Member Saved State Strip */}
        {activeMember && (
          <div className="px-4 py-2 rounded-2xl bg-sky-500/10 border border-sky-400/25 flex flex-wrap items-center justify-between gap-2 text-xs text-sky-200">
            <span>
              Viewing <strong>{activeMember.displayName}</strong> ({activeMember.personaType}) • Health:{' '}
              <span className="text-slate-300">{activeMember.healthConditions}</span> • Saved Layout:{' '}
              <strong>{seniorMode ? 'Easy View' : 'Standard'}</strong> / <strong>{lang.toUpperCase()}</strong> /{' '}
              <strong>{activeTab === 'history' ? 'History & Outlook' : 'Live Shield'}</strong>
            </span>
            <button
              onClick={() => {
                const next = !compactMap;
                setCompactMap(next);
                persistMemberState(activeMember.id, { compactMap: next });
              }}
              className="px-2.5 py-1 rounded-xl bg-white/10 hover:bg-white/20 text-[11px] font-semibold"
            >
              {compactMap ? 'Expand Map Layout' : 'Compact Map Layout'}
            </button>
          </div>
        )}

        {/* Real-time SSE Interception / Inversion Alert Banner */}
        {liveAlert && (
          <div className="rounded-2xl p-4 bg-gradient-to-r from-rose-600/30 via-orange-600/25 to-amber-500/20 border border-rose-400/40 flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-start gap-3">
              <AlertTriangle className="w-6 h-6 text-amber-300 shrink-0 mt-0.5" />
              <div>
                <div className="font-bold text-sm text-white">
                  {isHi ? liveAlert.titleHi : liveAlert.titleEn} • {liveAlert.grapStage.replace('_', ' ')}
                </div>
                <p className="text-xs text-slate-200 mt-0.5">
                  {isHi ? liveAlert.messageHi : liveAlert.messageEn}
                </p>
              </div>
            </div>
            <button
              onClick={() => setLiveAlert(null)}
              className="min-h-[40px] px-3 rounded-xl bg-white/10 hover:bg-white/20 text-xs font-semibold"
            >
              Dismiss
            </button>
          </div>
        )}

        {/* ==================== TAB VIEW: LIVE SHIELD vs 7-DAY HISTORY & 3-DAY OUTLOOK ==================== */}
        {activeTab === 'history' ? (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            {/* 7-Day Historical Telemetry & Exposure Trend */}
            <section className="lg:col-span-7 glass-card rounded-3xl p-5 sm:p-6 space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h2 className="text-base font-bold text-white flex items-center gap-2">
                    <History className="w-5 h-5 text-sky-400" />
                    {isHi ? 'पिछले 7 दिनों का AQI और मौसम इतिहास' : 'Last 7 Days AQI, Weather & Exposure History'}
                  </h2>
                  <p className="text-xs text-slate-400">
                    {data.resolvedLocationLabel} • CPCB NAQI daily average vs peak
                  </p>
                </div>
                <span className="px-3 py-1 rounded-full bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs font-bold">
                  7d Total Avoided: {data.pm25SavedTotalUg} µg PM2.5
                </span>
              </div>

              {/* 7-Day Visual Bar Chart */}
              <div className="grid grid-cols-7 gap-2 sm:gap-3 pt-2">
                {data.history7d.map((day) => (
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
                      {day.wellnessMood === 'FRESH' ? '😊' : day.wellnessMood === 'BREATHLESS' ? '😷' : '😐'}
                    </span>
                  </div>
                ))}
              </div>

              {/* Daily Breakdown Table */}
              <div className="space-y-2 pt-2">
                {data.history7d.map((day) => (
                  <div
                    key={`row-${day.dateLabel}`}
                    className="px-3.5 py-2.5 rounded-2xl bg-white/5 border border-white/5 flex flex-wrap items-center justify-between gap-2 text-xs"
                  >
                    <div className="flex items-center gap-2.5">
                      <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: day.colorHex }} />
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

            {/* 3-Day Future Outlook & Proactive Recommendations */}
            <aside className="lg:col-span-5 glass-card rounded-3xl p-5 sm:p-6 space-y-4">
              <div>
                <h2 className="text-base font-bold text-white flex items-center gap-2">
                  <CalendarDays className="w-5 h-5 text-emerald-400" />
                  {isHi ? 'अगले 3 दिनों का पूर्वानुमान व सुझाव' : 'Next 3 Days Outlook & Future Recommendations'}
                </h2>
                <p className="text-xs text-slate-400">
                  Proactive smog &amp; thermal inversion advisories tailored for {activeMember ? activeMember.displayName : data.familyName}
                </p>
              </div>

              <div className="space-y-3.5">
                {data.futureOutlook3d.map((day) => {
                  const rec = isHi ? day.recommendationHi : day.recommendationEn;
                  const weatherSummary = isHi ? day.weatherSummaryHi : day.weatherSummaryEn;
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
                        {weatherSummary}
                      </div>

                      <p className="text-xs text-slate-200 leading-relaxed">{rec}</p>

                      <div className="flex items-center justify-between pt-1">
                        <span className="text-[11px] text-slate-400">
                          Model confidence: {day.confidencePercent}%
                        </span>
                        <button
                          onClick={() => speakCard(`${day.dayLabel}. Projected AQI ${day.projectedAqi}. ${rec}`)}
                          className="min-h-[36px] px-3 rounded-xl bg-white/5 hover:bg-white/15 text-xs font-semibold flex items-center gap-1 text-sky-300"
                        >
                          <Volume2 className="w-3.5 h-3.5" />
                          {isHi ? 'सुनें' : 'Listen'}
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            </aside>
          </div>
        ) : (
          /* ==================== TAB VIEW: LIVE AIR SHIELD (3-ZONE DASHBOARD) ==================== */
          <main className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            {/* ==================== ZONE 2: LIVE PULSE, 12H FORECAST & MAP ==================== */}
            <section className="lg:col-span-7 space-y-5">
              {/* 3-Second Glanceability Hero Card: ONLY 3 core items */}
              <div className="glass-card rounded-3xl p-5 sm:p-6">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-5">
                  <div className="flex items-center gap-5">
                    <div
                      className="w-28 h-28 rounded-full flex flex-col items-center justify-center shrink-0 border-4 shadow-xl"
                      style={{
                        borderColor: data.status.colorHex,
                        background: `radial-gradient(circle, ${data.status.colorHex}33, rgba(15,23,42,0.9))`
                      }}
                    >
                      <span className="text-3xl font-extrabold tracking-tight text-white">
                        {data.status.aqi}
                      </span>
                      <span className="text-[11px] uppercase tracking-wider text-slate-300 font-semibold">
                        CPCB AQI
                      </span>
                    </div>

                    <div className="space-y-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span
                          className="px-3 py-1 rounded-full text-xs font-extrabold uppercase tracking-wide"
                          style={{ backgroundColor: data.status.colorHex, color: data.status.textColorHex }}
                        >
                          {isHi ? data.status.categoryHi : data.status.category}
                        </span>
                        {data.status.grapStage !== 'NORMAL' && (
                          <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-amber-500/20 text-amber-300 border border-amber-400/30">
                            GRAP {data.status.grapStage.replace('STAGE_', 'Stage ')}
                          </span>
                        )}
                      </div>

                      <p className="text-sm sm:text-base font-semibold text-white leading-snug max-w-md">
                        {isHi ? data.status.safetyVerdictHi : data.status.safetyVerdictEn}
                      </p>

                      <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs font-semibold">
                        <Clock className="w-4 h-4 shrink-0" />
                        {isHi ? data.status.safeOutdoorWindowHi : data.status.safeOutdoorWindowEn}
                      </div>
                    </div>
                  </div>
                </div>

                {/* Compact 6-pollutant CPCB strip + GRAP advisory */}
                <div className="mt-5 pt-4 border-t border-white/10 flex flex-wrap items-center justify-between gap-3">
                  <div className="flex flex-wrap gap-2">
                    {[
                      { k: 'PM2.5', v: `${Math.round(data.pollutants.pm25)}` },
                      { k: 'PM10', v: `${Math.round(data.pollutants.pm10)}` },
                      { k: 'NO2', v: `${Math.round(data.pollutants.no2)}` },
                      { k: 'SO2', v: `${Math.round(data.pollutants.so2)}` },
                      { k: 'CO', v: `${data.pollutants.co.toFixed(1)}` },
                      { k: 'O3', v: `${Math.round(data.pollutants.o3)}` }
                    ].map((p) => (
                      <span
                        key={p.k}
                        className="px-2.5 py-1 rounded-xl bg-white/5 border border-white/10 text-xs text-slate-300"
                      >
                        <span className="text-slate-400 mr-1">{p.k}</span>
                        <strong className="text-white">{p.v}</strong>
                      </span>
                    ))}
                  </div>
                  <span className="text-xs text-amber-200/90">
                    {isHi ? data.status.grapAdvisoryHi : data.status.grapAdvisoryEn}
                  </span>
                </div>
              </div>

              {/* 12-Hour Forecast Band (GO / WAIT / AVOID traffic lights in Senior View) */}
              <div className="glass-card rounded-3xl p-5">
                <div className="flex items-center justify-between mb-3">
                  <h2 className="text-sm font-bold text-slate-200">
                    {seniorMode
                      ? isHi
                        ? 'अगले 12 घंटे: जाएं / रुकें / बचें'
                        : 'Next 12 Hours: GO / WAIT / AVOID'
                      : isHi
                        ? '12 घंटे का स्मॉग पूर्वानुमान'
                        : '12-Hour Thermal Inversion & Safe-Hour Band'}
                  </h2>
                  <span className="text-xs text-slate-400">IST</span>
                </div>

                <div className="grid grid-cols-4 sm:grid-cols-6 md:grid-cols-12 gap-2">
                  {data.forecast12h.map((slot) => {
                    const badgeBg =
                      slot.trafficLight === 'GO'
                        ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40'
                        : slot.trafficLight === 'WAIT'
                          ? 'bg-amber-500/20 text-amber-300 border-amber-500/40'
                          : 'bg-rose-500/20 text-rose-300 border-rose-500/40';
                    return (
                      <div
                        key={slot.hourLabel}
                        title={`${slot.hourLabel}: AQI ${slot.predictedAqi} (${slot.triggerNote})`}
                        className="flex flex-col items-center gap-1.5 p-2 rounded-2xl bg-white/5 border border-white/5"
                      >
                        <span className="text-[11px] text-slate-400 font-medium">{slot.hourLabel}</span>
                        {seniorMode ? (
                          <span className={`px-2 py-1 rounded-lg text-[11px] font-extrabold border ${badgeBg}`}>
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
                    );
                  })}
                </div>
              </div>

              {/* Interactive Route & Community Hazard Pin Map + Micro-Widgets */}
              <div className="glass-card rounded-3xl p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-sm font-bold text-white flex items-center gap-2">
                      <MapPin className="w-4 h-4 text-emerald-400" />
                      {isHi ? 'सुरक्षित मार्ग और सामुदायिक स्मॉग पिन' : 'Safe Corridor & Community Hazard Map'}
                    </h2>
                    <p className="text-xs text-slate-400">
                      {data.resolvedLocationLabel} • Indexed Haversine hotspot detection
                    </p>
                  </div>
                  <button
                    disabled={busyAction}
                    onClick={() => handlePinHazard(data.activeLat + 0.003, data.activeLon + 0.002)}
                    className="min-h-[44px] px-3.5 rounded-2xl bg-orange-500/20 hover:bg-orange-500/30 border border-orange-400/30 text-orange-200 text-xs font-bold flex items-center gap-1.5"
                  >
                    <Flame className="w-4 h-4" />
                    1-Tap Pin Smoke Hazard
                  </button>
                </div>

                <LeafletMap
                  activeLat={data.activeLat}
                  activeLon={data.activeLon}
                  hotspots={data.hotspots}
                  routes={data.routes}
                  simulatingMove={simulatingMove}
                  compact={compactMap}
                  onPinHazard={handlePinHazard}
                />

                {/* Civic Micro-Features: Choice Impact Mini-Slider & Filter Lifespan Bar */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-1">
                  <div className="p-4 rounded-2xl bg-white/5 border border-white/10 space-y-2.5">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-sky-300 flex items-center gap-1.5">
                        <TrainFront className="w-4 h-4" />
                        Choice Impact: Two-Wheeler vs AC Metro
                      </span>
                      <span className="text-xs font-mono text-slate-300">{commuteKm} km</span>
                    </div>
                    <input
                      type="range"
                      min={2}
                      max={30}
                      value={commuteKm}
                      onChange={(e) => {
                        const val = Number(e.target.value);
                        setCommuteKm(val);
                        persistMemberState(activeMemberId, { commuteKm: val });
                      }}
                      aria-label="Commute distance in km"
                      className="w-full accent-emerald-400 cursor-pointer"
                    />
                    <div className="flex items-center justify-between text-xs">
                      <span className="text-rose-300">Scooter: {scooterPm25Ug} µg PM2.5</span>
                      <span className="text-emerald-300 font-bold">
                        Metro saves {scooterPm25Ug - metroPm25Ug} µg &amp; {metroCo2SavedG}g CO2
                      </span>
                    </div>
                  </div>

                  <div className="p-4 rounded-2xl bg-white/5 border border-white/10 space-y-2.5">
                    <span className="text-xs font-bold text-emerald-300 block">
                      Smart N95 &amp; HEPA Filter Lifespan
                    </span>
                    {data.filters.map((f) => (
                      <div key={f.id} className="space-y-1">
                        <div className="flex items-center justify-between text-xs">
                          <span className="text-slate-200 truncate">{f.label}</span>
                          <div className="flex items-center gap-1.5 shrink-0">
                            <span className="text-slate-400">{Math.round(f.remainingPercent)}% left</span>
                            <button
                              disabled={busyAction}
                              onClick={() => handleFilterLog(f.id, false)}
                              className="px-2 py-0.5 rounded-lg bg-white/10 hover:bg-white/20 text-[11px]"
                            >
                              +4h
                            </button>
                            <button
                              disabled={busyAction}
                              onClick={() => handleFilterLog(f.id, true)}
                              className="px-2 py-0.5 rounded-lg bg-emerald-500/20 hover:bg-emerald-500/30 text-emerald-300 text-[11px]"
                            >
                              Reset
                            </button>
                          </div>
                        </div>
                        <div className="h-2 rounded-full bg-slate-900 overflow-hidden">
                          <div
                            className={`h-full rounded-full ${
                              f.remainingPercent < 25 ? 'bg-rose-500' : 'bg-emerald-400'
                            }`}
                            style={{ width: `${Math.max(4, f.remainingPercent)}%` }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </section>

            {/* ==================== ZONE 3: SMART GENAI ACTIONS, IMPACT & WELLNESS ==================== */}
            <aside className="lg:col-span-5 space-y-5">
              <div className="glass-card rounded-3xl p-5 space-y-4">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Sparkles className="w-5 h-5 text-sky-400" />
                    <h2 className="text-base font-bold">
                      {isHi ? 'आज के 3 प्रमुख बचाव कदम' : 'Top 3 Smart Actions'}
                    </h2>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] px-2.5 py-1 rounded-full bg-sky-500/15 text-sky-300 border border-sky-500/30 font-semibold">
                      {data.aiEngineMode === 'GEMINI_LIVE' ? 'Gemini Live' : 'Smart Rule Engine'}
                    </span>
                    <button
                      disabled={busyAction}
                      onClick={async () => {
                        setBusyAction(true);
                        try {
                          await api.refreshActions(data.cityKey, persona);
                          await loadDashboard(city, persona, inversionSpike, gpsCoords);
                        } finally {
                          setBusyAction(false);
                        }
                      }}
                      title="Refresh AI recommendations"
                      className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bg-white/5 hover:bg-white/10"
                    >
                      <RefreshCw className={`w-4 h-4 ${busyAction ? 'animate-spin' : ''}`} />
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div className="p-3.5 rounded-2xl bg-emerald-500/10 border border-emerald-500/25">
                    <div className="text-xs text-emerald-300 font-medium">
                      {isHi ? 'PM2.5 बचाव' : 'PM2.5 Exposure Saved'}
                    </div>
                    <div className="text-2xl font-extrabold text-white mt-0.5">
                      {data.pm25SavedTotalUg} <span className="text-xs font-semibold text-emerald-300">µg</span>
                    </div>
                  </div>
                  <div className="p-3.5 rounded-2xl bg-sky-500/10 border border-sky-500/25">
                    <div className="text-xs text-sky-300 font-medium">
                      {isHi ? 'CO2 बचत' : 'CO2 Emissions Saved'}
                    </div>
                    <div className="text-2xl font-extrabold text-white mt-0.5">
                      {(data.co2SavedTotalG / 1000).toFixed(2)}{' '}
                      <span className="text-xs font-semibold text-sky-300">kg</span>
                    </div>
                  </div>
                </div>

                <div className="space-y-3">
                  {data.actions.map((action) => {
                    const done = action.status === 'COMPLETED';
                    const title = isHi ? action.titleHi : action.titleEn;
                    const desc = isHi ? action.descriptionHi : action.descriptionEn;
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
                              {title}
                            </h3>
                            <p className="text-xs text-slate-300 leading-relaxed">{desc}</p>
                          </div>

                          <div className="flex flex-col gap-2 shrink-0">
                            <button
                              disabled={busyAction}
                              onClick={() => handleToggleDone(action.id, action.status)}
                              className={`min-h-[48px] px-3.5 rounded-2xl text-xs font-bold flex items-center gap-1.5 transition ${
                                done
                                  ? 'bg-emerald-500 text-slate-950'
                                  : 'bg-white text-slate-950 hover:bg-emerald-300'
                              }`}
                            >
                              <Check className="w-4 h-4" />
                              {done ? 'Done ✓' : isHi ? 'किया ✓' : 'Done ✓'}
                            </button>

                            <button
                              onClick={() => speakCard(`${title}. ${desc}`)}
                              aria-label="Read remedy aloud"
                              className="min-h-[40px] px-3 rounded-xl bg-white/5 hover:bg-white/15 text-xs font-semibold flex items-center justify-center gap-1 text-slate-300"
                            >
                              <Volume2 className="w-4 h-4 text-sky-300" />
                              {isHi ? 'सुनें' : 'Listen'}
                            </button>
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              <div className="glass-card rounded-3xl p-5 space-y-3">
                <div className="flex items-center justify-between">
                  <h2 className="text-sm font-bold">
                    {isHi ? 'परिवार का दैनिक स्वास्थ्य हाल' : 'Quick Family Wellness Check-In'}
                  </h2>
                  {data.recentCheckins[0] && (
                    <span className="text-xs text-slate-400">
                      Last: {data.recentCheckins[0].mood.replace('_', ' ')}
                    </span>
                  )}
                </div>

                <div className="grid grid-cols-3 gap-2.5">
                  {(
                    [
                      { mood: 'FRESH', emoji: '😊', label: isHi ? 'ताज़ा' : 'Fresh' },
                      { mood: 'MILD_IRRITATION', emoji: '😐', label: isHi ? 'हल्की खराश' : 'Mild Irritation' },
                      { mood: 'BREATHLESS', emoji: '😷', label: isHi ? 'सांस में भारीपन' : 'Breathless' }
                    ] as const
                  ).map((item) => (
                    <button
                      key={item.mood}
                      disabled={busyAction}
                      onClick={() => handleCheckin(item.mood)}
                      className="min-h-[56px] p-3 rounded-2xl bg-white/5 hover:bg-white/15 border border-white/10 flex flex-col items-center justify-center gap-1 transition"
                    >
                      <span className="text-2xl">{item.emoji}</span>
                      <span className="text-xs font-semibold text-slate-200">{item.label}</span>
                    </button>
                  ))}
                </div>
              </div>
            </aside>
          </main>
        )}
      </div>

      {/* Toast Feedback */}
      {toast && (
        <div className="fixed top-5 right-5 z-[900] max-w-sm px-4 py-3 rounded-2xl bg-slate-900/95 border border-emerald-400/40 text-xs font-semibold text-emerald-200 shadow-2xl">
          {toast}
        </div>
      )}

      {/* ==================== FLOATING LIVE DEMO SIMULATOR PILL ==================== */}
      <div className="fixed bottom-4 inset-x-0 z-[800] flex justify-center px-4 pointer-events-none">
        <div className="pointer-events-auto glass-card rounded-full px-3 py-2 flex flex-wrap items-center justify-center gap-2 border border-sky-400/30 shadow-2xl">
          <span className="text-xs font-bold text-sky-300 px-2 hidden sm:inline">Live Demo Simulator:</span>
          <button
            disabled={busyAction}
            onClick={handleSimulateMove}
            className="min-h-[44px] px-4 rounded-full bg-rose-500 hover:bg-rose-400 text-white text-xs font-bold flex items-center gap-1.5 transition"
          >
            <Navigation className="w-3.5 h-3.5" />
            Simulate Moving into Smog Hotspot
          </button>
          <button
            disabled={busyAction}
            onClick={handleSimulateInversion}
            className="min-h-[44px] px-4 rounded-full bg-amber-400 hover:bg-amber-300 text-slate-950 text-xs font-bold flex items-center gap-1.5 transition"
          >
            <AlertTriangle className="w-3.5 h-3.5" />
            Simulate 7 PM Inversion Spike
          </button>
          {(simulatingMove || inversionSpike) && (
            <button
              disabled={busyAction}
              onClick={handleResetDemo}
              className="min-h-[44px] px-3.5 rounded-full bg-white/10 hover:bg-white/20 text-xs font-semibold"
            >
              Reset
            </button>
          )}
        </div>
      </div>

      <PrivacyVaultModal
        open={privacyOpen}
        onClose={() => setPrivacyOpen(false)}
        locationTrackingEnabled={data.locationTrackingEnabled}
        promptPreview={data.sanitizedPromptPreview}
        onPrivacyChanged={() => loadDashboard(city, persona, inversionSpike, gpsCoords)}
      />

      <AuthModal
        open={authOpen}
        onClose={() => setAuthOpen(false)}
        onAuthenticated={() => loadDashboard(city, persona, inversionSpike, gpsCoords)}
      />

      <FamilyModeModal
        open={familyOpen}
        onClose={() => setFamilyOpen(false)}
        members={data.members}
        activeMemberId={activeMemberId}
        currentCity={data.cityKey}
        onSelectMember={handleSelectFamilyMember}
        onMembersChanged={() => loadDashboard(city, persona, inversionSpike, gpsCoords)}
      />
    </div>
  );
}

export default App;
