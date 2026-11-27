import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import { SUPPORTED_LANGUAGES, getSpeechLang } from '../i18n';
import {
  DashboardData,
  DashboardTab,
  FamilyMember,
  Language,
  MemberUiPreferences,
  PersonaType,
  SseAlertPayload,
  TelemetryEvaluateResponse
} from '../types';
import { useLocationSearch } from './useLocationSearch';
import { useToast } from './useToast';

function buildAlertFromEvaluation(
  alertType: SseAlertPayload['alertType'],
  res: TelemetryEvaluateResponse
): SseAlertPayload {
  return {
    alertType,
    aqi: res.aqi,
    grapStage: res.grapStage,
    titleEn: res.alertTitleEn,
    titleHi: res.alertTitleHi,
    messageEn: res.alertMessageEn,
    messageHi: res.alertMessageHi,
    timestamp: new Date().toISOString()
  };
}

/**
 * Coordinates dashboard data loading, real-time SSE alerts, per-member UI persistence,
 * and household safety/demo interactions.
 */
export function useDashboardController() {
  const { toast, showToast } = useToast();
  const loc = useLocationSearch(showToast);
  const { city, setCity, gpsCoords, gpsAttempted } = loc;

  const [data, setData] = useState<DashboardData | null>(null);
  const [activeMemberId, setActiveMemberId] = useState<number | null>(null);
  const [persona, setPersona] = useState<PersonaType>('ALL');
  const [seniorMode, setSeniorMode] = useState(false);
  const [lang, setLang] = useState<Language>('en');
  const [activeTab, setActiveTab] = useState<DashboardTab>('live');
  const [commuteKm, setCommuteKm] = useState(10);
  const [compactMap, setCompactMap] = useState(false);

  const [inversionSpike, setInversionSpike] = useState(false);
  const [simulatingMove, setSimulatingMove] = useState(false);
  const [liveAlert, setLiveAlert] = useState<SseAlertPayload | null>(null);
  const [loading, setLoading] = useState(true);
  const [busyAction, setBusyAction] = useState(false);

  const fetchDashboard = useCallback(
    async (
      targetCity: string | undefined,
      targetPersona: PersonaType,
      spike: boolean,
      coords: { lat: number; lon: number; label?: string } | null
    ): Promise<DashboardData | null> => {
      return api.getDashboard({
        city: coords ? undefined : targetCity,
        persona: targetPersona,
        inversionSpike: spike,
        lat: coords?.lat ?? null,
        lon: coords?.lon ?? null,
        locationLabel: coords?.label ?? null
      });
    },
    []
  );

  const reloadCurrentDashboard = useCallback(async () => {
    try {
      const res = await fetchDashboard(city, persona, inversionSpike, gpsCoords);
      if (!res) return;
      setData(res);
      if (gpsCoords) setCity(res.cityKey);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to reach VayuKavach API');
    } finally {
      setLoading(false);
    }
  }, [city, persona, inversionSpike, gpsCoords, fetchDashboard, setCity, showToast]);

  useEffect(() => {
    if (!gpsAttempted) return;
    let active = true;
    void (async () => {
      try {
        const res = await fetchDashboard(city, persona, inversionSpike, gpsCoords);
        if (!active || !res) return;
        setData(res);
        if (gpsCoords) setCity(res.cityKey);
      } catch (err) {
        if (active)
          showToast(err instanceof Error ? err.message : 'Unable to reach VayuKavach API');
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [gpsAttempted, city, persona, inversionSpike, gpsCoords, fetchDashboard, setCity, showToast]);

  useEffect(() => {
    document.documentElement.classList.toggle('senior-view', seniorMode);
  }, [seniorMode]);

  useEffect(() => {
    document.documentElement.lang = lang;
  }, [lang]);

  useEffect(() => {
    const es = new EventSource(api.sseUrl);
    es.addEventListener('smog-alert', (event) => {
      try {
        setLiveAlert(JSON.parse((event as MessageEvent).data) as SseAlertPayload);
      } catch {
        // Ignore SSE keepalive frames without JSON payload.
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
          prev
            ? { ...prev, members: prev.members.map((m) => (m.id === updated.id ? updated : m)) }
            : prev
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
      if (cached) prefs = { ...prefs, ...JSON.parse(cached) };
    } catch {
      // Fallback cleanly to persisted backend preferences.
    }

    const validLang = SUPPORTED_LANGUAGES.some((l) => l.code === prefs.lang) ? prefs.lang : 'en';
    setSeniorMode(Boolean(prefs.seniorMode));
    setLang(validLang);
    setActiveTab(prefs.activeTab === 'history' ? 'history' : 'live');
    setCommuteKm(typeof prefs.commuteKm === 'number' ? prefs.commuteKm : 10);
    setCompactMap(Boolean(prefs.compactMap));
    if (prefs.preferredCity && !gpsCoords) setCity(prefs.preferredCity);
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
      setLiveAlert(buildAlertFromEvaluation('MOVING_INTERCEPTION', res));
      const updated = await fetchDashboard(city, persona, false, gpsCoords);
      if (updated) setData(updated);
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
      setLiveAlert(buildAlertFromEvaluation('INVERSION_SPIKE', res));
      const updated = await fetchDashboard(city, persona, true, gpsCoords);
      if (updated) setData(updated);
    });
  };

  const resetDemo = () => {
    setSimulatingMove(false);
    setInversionSpike(false);
    setLiveAlert(null);
    void runBusy(async () => {
      setData(await api.resetDemo(city));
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

  const refreshActions = () =>
    !data
      ? Promise.resolve()
      : runBusy(async () => {
          await api.refreshActions(data.cityKey, persona);
          await reloadCurrentDashboard();
        });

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
    ...loc,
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
    inversionSpike,
    setInversionSpike,
    simulatingMove,
    setSimulatingMove,
    liveAlert,
    setLiveAlert,
    toast,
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
