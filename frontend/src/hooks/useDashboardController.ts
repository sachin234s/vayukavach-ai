import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../api';
import { SUPPORTED_LANGUAGES, getSpeechLang } from '../i18n';
import {
  DashboardData,
  DashboardTab,
  FamilyMember,
  Language,
  LocationSearchResult,
  MemberUiPreferences,
  PersonaType,
  SseAlertPayload
} from '../types';

export interface GpsSelection {
  lat: number;
  lon: number;
  label?: string;
}

/**
 * Encapsulates dashboard fetching, SSE real-time alert subscription, geolocation detection,
 * per-member UI state persistence, and household safety workflow handlers.
 */
export function useDashboardController() {
  const [data, setData] = useState<DashboardData | null>(null);
  const [city, setCity] = useState<string>('DELHI');
  const [gpsCoords, setGpsCoords] = useState<GpsSelection | null>(null);
  const [gpsAttempted, setGpsAttempted] = useState(() => !('geolocation' in navigator));

  const [activeMemberId, setActiveMemberId] = useState<number | null>(null);
  const [persona, setPersona] = useState<PersonaType>('ALL');
  const [seniorMode, setSeniorMode] = useState(false);
  const [lang, setLang] = useState<Language>('en');
  const [activeTab, setActiveTab] = useState<DashboardTab>('live');
  const [commuteKm, setCommuteKm] = useState(10);
  const [compactMap, setCompactMap] = useState(false);

  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<LocationSearchResult[]>([]);
  const [searchOpen, setSearchOpen] = useState(false);

  const [inversionSpike, setInversionSpike] = useState(false);
  const [simulatingMove, setSimulatingMove] = useState(false);
  const [liveAlert, setLiveAlert] = useState<SseAlertPayload | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [busyAction, setBusyAction] = useState(false);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
      toastTimerRef.current = null;
    }, 4500);
  }, []);

  useEffect(() => {
    return () => {
      if (toastTimerRef.current !== null) {
        window.clearTimeout(toastTimerRef.current);
      }
    };
  }, []);

  const requestCurrentGps = useCallback(
    (silent = false) => {
      if (!('geolocation' in navigator)) {
        queueMicrotask(() => setGpsAttempted(true));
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

  useEffect(() => {
    if (!('geolocation' in navigator)) {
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
      },
      () => {
        setGpsAttempted(true);
      },
      { enableHighAccuracy: false, timeout: 4000, maximumAge: 180000 }
    );
  }, []);

  const loadDashboard = useCallback(
    async (
      targetCity: string | undefined,
      targetPersona: PersonaType,
      spike: boolean,
      coords: GpsSelection | null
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

  const reloadCurrentDashboard = useCallback(
    () => loadDashboard(city, persona, inversionSpike, gpsCoords),
    [city, persona, inversionSpike, gpsCoords, loadDashboard]
  );

  useEffect(() => {
    if (!gpsAttempted) return;
    let active = true;
    void (async () => {
      try {
        const res = await api.getDashboard({
          city: gpsCoords ? undefined : city,
          persona,
          inversionSpike,
          lat: gpsCoords?.lat ?? null,
          lon: gpsCoords?.lon ?? null,
          locationLabel: gpsCoords?.label ?? null
        });
        if (!active) return;
        setData(res);
        if (gpsCoords) {
          setCity(res.cityKey);
        }
      } catch (err) {
        if (active) {
          showToast(err instanceof Error ? err.message : 'Unable to reach VayuKavach API');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    })();
    return () => {
      active = false;
    };
  }, [gpsAttempted, city, persona, inversionSpike, gpsCoords, showToast]);

  useEffect(() => {
    document.documentElement.classList.toggle('senior-view', seniorMode);
  }, [seniorMode]);

  useEffect(() => {
    if (!searchOpen) return;
    const timer = window.setTimeout(async () => {
      try {
        const res = await api.searchLocations(searchQuery);
        setSearchResults(res);
      } catch {
        setSearchResults([]);
      }
    }, 220);
    return () => window.clearTimeout(timer);
  }, [searchQuery, searchOpen]);

  useEffect(() => {
    const es = new EventSource(api.sseUrl);
    es.addEventListener('smog-alert', (event) => {
      try {
        const parsed = JSON.parse((event as MessageEvent).data) as SseAlertPayload;
        setLiveAlert(parsed);
      } catch {
        // Ignore heartbeat frames that do not carry JSON payloads.
      }
    });
    return () => es.close();
  }, []);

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
          prev ? { ...prev, members: prev.members.map((m) => (m.id === updated.id ? updated : m)) } : prev
        );
      } catch {
        // Local storage preserves layout state during transient offline windows.
      }
    },
    [seniorMode, lang, activeTab, commuteKm, compactMap, city]
  );

  const selectFamilyMember = (member: FamilyMember | null) => {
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

    let prefs = member.uiPreferences;
    try {
      const cached = localStorage.getItem(`vk_member_prefs_${member.id}`);
      if (cached) {
        prefs = { ...prefs, ...JSON.parse(cached) };
      }
    } catch {
      // Fallback cleanly to persisted server preferences.
    }

    const validLang = SUPPORTED_LANGUAGES.some((l) => l.code === prefs.lang) ? prefs.lang : 'en';
    setSeniorMode(Boolean(prefs.seniorMode));
    setLang(validLang);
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
    utter.lang = getSpeechLang(lang);
    utter.rate = seniorMode ? 0.88 : 1.0;
    window.speechSynthesis.speak(utter);
  };

  const runBusy = async (task: () => Promise<void>) => {
    setBusyAction(true);
    try {
      await task();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Action failed. Please try again.');
    } finally {
      setBusyAction(false);
    }
  };

  const simulateMove = () => {
    if (!data) return;
    setSimulatingMove(true);
    void runBusy(async () => {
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
    });
  };

  const simulateInversion = () => {
    if (!data) return;
    setInversionSpike(true);
    void runBusy(async () => {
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
    });
  };

  const resetDemo = () => {
    setSimulatingMove(false);
    setInversionSpike(false);
    setLiveAlert(null);
    void runBusy(async () => {
      const res = await api.resetDemo(city);
      setData(res);
      showToast('Demo simulation reset to baseline.');
    });
  };

  const toggleActionDone = (id: number, currentStatus: string) =>
    runBusy(async () => {
      const nextStatus = currentStatus === 'COMPLETED' ? 'PENDING' : 'COMPLETED';
      const res = await api.updateActionStatus(id, nextStatus);
      showToast(lang === 'hi' ? res.aiAdaptationNoteHi : res.aiAdaptationNoteEn);
      await reloadCurrentDashboard();
    });

  const refreshActions = () => {
    if (!data) return Promise.resolve();
    return runBusy(async () => {
      await api.refreshActions(data.cityKey, persona);
      await reloadCurrentDashboard();
    });
  };

  const recordCheckin = (mood: 'FRESH' | 'MILD_IRRITATION' | 'BREATHLESS') => {
    if (!data) return;
    void runBusy(async () => {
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
      await reloadCurrentDashboard();
    });
  };

  const pinHazard = (lat: number, lon: number) =>
    runBusy(async () => {
      await api.createHazardPin({
        cityKey: data?.cityKey || city,
        lat,
        lon,
        triggerType: 'Open Garbage / Biomass Smoke',
        label: 'Reported Smoke Plume'
      });
      showToast('Community Hazard Pin added (auto-expires in 4 hours).');
      await reloadCurrentDashboard();
    });

  const updateFilterLog = (equipmentId: number, resetReplaced: boolean) =>
    runBusy(async () => {
      await api.updateFilter({ equipmentId, addHours: resetReplaced ? 0 : 4, resetReplaced });
      await reloadCurrentDashboard();
    });

  return {
    data,
    loading,
    busyAction,
    city,
    setCity,
    gpsCoords,
    setGpsCoords,
    activeMemberId,
    persona,
    seniorMode,
    setSeniorMode,
    lang,
    setLang,
    activeTab,
    setActiveTab,
    commuteKm,
    setCommuteKm,
    compactMap,
    setCompactMap,
    searchQuery,
    setSearchQuery,
    searchResults,
    searchOpen,
    setSearchOpen,
    inversionSpike,
    setInversionSpike,
    simulatingMove,
    setSimulatingMove,
    liveAlert,
    setLiveAlert,
    toast,
    requestCurrentGps,
    reloadCurrentDashboard,
    persistMemberState,
    selectFamilyMember,
    speakCard,
    simulateMove,
    simulateInversion,
    resetDemo,
    toggleActionDone,
    refreshActions,
    recordCheckin,
    pinHazard,
    updateFilterLog
  };
}
