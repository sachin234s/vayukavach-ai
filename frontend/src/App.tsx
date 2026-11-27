import { useState } from 'react';
import { Flame, MapPin, Wind } from 'lucide-react';
import { getAuthToken, setAuthToken } from './api';
import { AuthModal } from './components/AuthModal';
import { CivicMicroWidgets } from './components/CivicMicroWidgets';
import { DemoSimulatorBar } from './components/DemoSimulatorBar';
import { FamilyModeBar } from './components/FamilyModeBar';
import { FamilyModeModal } from './components/FamilyModeModal';
import { Forecast12hCard } from './components/Forecast12hCard';
import { HeroAqiCard } from './components/HeroAqiCard';
import { HistoryOutlookView } from './components/HistoryOutlookView';
import { LeafletMap } from './components/LeafletMap';
import { NavbarHeader } from './components/NavbarHeader';
import { PrivacyVaultModal } from './components/PrivacyVaultModal';
import { SmartActionsPanel } from './components/SmartActionsPanel';
import { SseAlertBanner } from './components/SseAlertBanner';
import { WeatherHeader } from './components/WeatherHeader';
import { WellnessCheckinCard } from './components/WellnessCheckinCard';
import { useDashboardController } from './hooks/useDashboardController';
import { getUiText } from './i18n';

/**
 * Top-level composition root connecting the VayuKavach dashboard controller hook
 * with focused atmospheric, routing, GenAI remedy, family mode, and DPDP privacy views.
 */
export function App() {
  const ctrl = useDashboardController();
  const [privacyOpen, setPrivacyOpen] = useState(false);
  const [authOpen, setAuthOpen] = useState(false);
  const [familyOpen, setFamilyOpen] = useState(false);

  if (ctrl.loading || !ctrl.data) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#0B0F17] text-slate-200">
        <div className="text-center space-y-3">
          <Wind className="w-10 h-10 text-emerald-400 animate-pulse mx-auto" />
          <p className="text-sm font-medium text-slate-400">
            Detecting location &amp; loading VayuKavach AI...
          </p>
        </div>
      </div>
    );
  }

  const { data } = ctrl;
  const ui = getUiText(ctrl.lang);
  const activeMember = data.members.find((m) => m.id === ctrl.activeMemberId) || null;

  return (
    <div className="min-h-screen bg-[#0B0F17] text-slate-100 pb-24">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-[1100] focus:px-4 focus:py-2 focus:rounded-xl focus:bg-sky-500 focus:text-slate-950 focus:font-bold focus:text-xs"
      >
        Skip to main content
      </a>
      <div
        className="pointer-events-none fixed inset-x-0 top-0 h-80 opacity-25 blur-3xl transition-colors duration-700"
        style={{
          background: `radial-gradient(circle at 30% 0%, ${data.status.colorHex}, transparent 65%)`
        }}
      />

      <div className="relative max-w-[1440px] mx-auto px-4 sm:px-6 pt-4 space-y-4">
        <WeatherHeader
          weather={data.weather}
          resolvedLocationLabel={data.resolvedLocationLabel}
          usingLiveGps={data.usingLiveGps}
          lang={ctrl.lang}
        />

        <header className="glass-card rounded-3xl px-4 py-3 space-y-3">
          <NavbarHeader
            isDemoMode={data.isDemoMode}
            familyName={data.familyName}
            homeGridId={data.homeGridId}
            city={ctrl.city}
            cities={data.cities}
            seniorMode={ctrl.seniorMode}
            lang={ctrl.lang}
            isLoggedIn={Boolean(getAuthToken())}
            searchQuery={ctrl.searchQuery}
            searchResults={ctrl.searchResults}
            searchOpen={ctrl.searchOpen}
            onCloseSearch={() => ctrl.setSearchOpen(false)}
            onSearchFocus={() => ctrl.setSearchOpen(true)}
            onSearchChange={(q) => {
              ctrl.setSearchQuery(q);
              ctrl.setSearchOpen(true);
            }}
            onSelectSearchResult={(loc) => {
              ctrl.setGpsCoords({ lat: loc.lat, lon: loc.lon, label: loc.label });
              ctrl.setCity(loc.cityKey);
              ctrl.setSearchQuery(loc.label);
              ctrl.setSearchOpen(false);
            }}
            onRequestGps={() => ctrl.requestCurrentGps(false)}
            onSelectCity={(nextCity) => {
              ctrl.setGpsCoords(null);
              ctrl.setSearchQuery('');
              ctrl.setCity(nextCity);
              ctrl.setInversionSpike(false);
              ctrl.setSimulatingMove(false);
              void ctrl.persistMemberState(ctrl.activeMemberId, { preferredCity: nextCity });
            }}
            onToggleSenior={() => {
              const next = !ctrl.seniorMode;
              ctrl.setSeniorMode(next);
              void ctrl.persistMemberState(ctrl.activeMemberId, { seniorMode: next });
            }}
            onChangeLang={(next) => {
              ctrl.setLang(next);
              void ctrl.persistMemberState(ctrl.activeMemberId, { lang: next });
            }}
            onOpenPrivacy={() => setPrivacyOpen(true)}
            onOpenAuth={() => setAuthOpen(true)}
            onSignOut={() => {
              setAuthToken(null);
              void ctrl.reloadCurrentDashboard();
            }}
          />

          <FamilyModeBar
            members={data.members}
            activeMemberId={ctrl.activeMemberId}
            activeTab={ctrl.activeTab}
            lang={ctrl.lang}
            onSelectMember={ctrl.selectFamilyMember}
            onOpenFamilyModal={() => setFamilyOpen(true)}
            onSelectTab={(tab) => {
              ctrl.setActiveTab(tab);
              void ctrl.persistMemberState(ctrl.activeMemberId, { activeTab: tab });
            }}
          />
        </header>

        {activeMember && (
          <div className="px-4 py-2 rounded-2xl bg-sky-500/10 border border-sky-400/25 flex flex-wrap items-center justify-between gap-2 text-xs text-sky-200">
            <span>
              Viewing <strong>{activeMember.displayName}</strong> ({activeMember.personaType}) •
              Health: <span className="text-slate-300">{activeMember.healthConditions}</span> •
              Saved Layout: <strong>{ctrl.seniorMode ? 'Easy View' : 'Standard'}</strong> /{' '}
              <strong>{ctrl.lang.toUpperCase()}</strong> /{' '}
              <strong>{ctrl.activeTab === 'history' ? 'History & Outlook' : 'Live Shield'}</strong>
            </span>
            <button
              type="button"
              onClick={() => {
                const next = !ctrl.compactMap;
                ctrl.setCompactMap(next);
                void ctrl.persistMemberState(activeMember.id, { compactMap: next });
              }}
              className="px-2.5 py-1 rounded-xl bg-white/10 hover:bg-white/20 text-[11px] font-semibold"
            >
              {ctrl.compactMap ? 'Expand Map Layout' : 'Compact Map Layout'}
            </button>
          </div>
        )}

        {ctrl.liveAlert && (
          <SseAlertBanner
            alert={ctrl.liveAlert}
            lang={ctrl.lang}
            onDismiss={() => ctrl.setLiveAlert(null)}
          />
        )}

        {ctrl.activeTab === 'history' ? (
          <div id="main-content">
            <HistoryOutlookView
              resolvedLocationLabel={data.resolvedLocationLabel}
              pm25SavedTotalUg={data.pm25SavedTotalUg}
              history7d={data.history7d}
              futureOutlook3d={data.futureOutlook3d}
              targetAudienceLabel={activeMember ? activeMember.displayName : data.familyName}
              lang={ctrl.lang}
              onSpeak={ctrl.speakCard}
            />
          </div>
        ) : (
          <main id="main-content" className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <section className="lg:col-span-7 space-y-5">
              <HeroAqiCard status={data.status} pollutants={data.pollutants} lang={ctrl.lang} />
              <Forecast12hCard
                forecast12h={data.forecast12h}
                seniorMode={ctrl.seniorMode}
                lang={ctrl.lang}
              />

              <div className="glass-card rounded-3xl p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-sm font-bold text-white flex items-center gap-2">
                      <MapPin className="w-4 h-4 text-emerald-400" />
                      {ui.mapTitle}
                    </h2>
                    <p className="text-xs text-slate-400">
                      {data.resolvedLocationLabel} • Indexed Haversine hotspot detection
                    </p>
                  </div>
                  <button
                    type="button"
                    disabled={ctrl.busyAction}
                    onClick={() =>
                      void ctrl.pinHazard(data.activeLat + 0.003, data.activeLon + 0.002)
                    }
                    className="min-h-[44px] px-3.5 rounded-2xl bg-orange-500/20 hover:bg-orange-500/30 border border-orange-400/30 text-orange-200 text-xs font-bold flex items-center gap-1.5"
                  >
                    <Flame className="w-4 h-4" />
                    {ui.pinHazardBtn}
                  </button>
                </div>

                <LeafletMap
                  activeLat={data.activeLat}
                  activeLon={data.activeLon}
                  hotspots={data.hotspots}
                  routes={data.routes}
                  simulatingMove={ctrl.simulatingMove}
                  compact={ctrl.compactMap}
                  onPinHazard={(lat, lon) => void ctrl.pinHazard(lat, lon)}
                />

                <CivicMicroWidgets
                  commuteKm={ctrl.commuteKm}
                  currentAqi={data.status.aqi}
                  filters={data.filters}
                  busyAction={ctrl.busyAction}
                  onChangeCommuteKm={(val) => {
                    ctrl.setCommuteKm(val);
                    void ctrl.persistMemberState(ctrl.activeMemberId, { commuteKm: val });
                  }}
                  onUpdateFilter={(id, resetReplaced) =>
                    void ctrl.updateFilterLog(id, resetReplaced)
                  }
                />
              </div>
            </section>

            <aside className="lg:col-span-5 space-y-5">
              <SmartActionsPanel
                actions={data.actions}
                aiEngineMode={data.aiEngineMode}
                pm25SavedTotalUg={data.pm25SavedTotalUg}
                co2SavedTotalG={data.co2SavedTotalG}
                lang={ctrl.lang}
                busyAction={ctrl.busyAction}
                onRefresh={() => void ctrl.refreshActions()}
                onToggleDone={(id, status) => void ctrl.toggleActionDone(id, status)}
                onSpeak={ctrl.speakCard}
              />

              <WellnessCheckinCard
                recentCheckins={data.recentCheckins}
                lang={ctrl.lang}
                busyAction={ctrl.busyAction}
                onCheckin={ctrl.recordCheckin}
              />
            </aside>
          </main>
        )}
      </div>

      {ctrl.toast && (
        <div
          role="status"
          aria-live="polite"
          className="fixed top-5 right-5 z-[900] max-w-sm px-4 py-3 rounded-2xl bg-slate-900/95 border border-emerald-400/40 text-xs font-semibold text-emerald-200 shadow-2xl"
        >
          {ctrl.toast}
        </div>
      )}

      <DemoSimulatorBar
        lang={ctrl.lang}
        busyAction={ctrl.busyAction}
        simulatingMove={ctrl.simulatingMove}
        inversionSpike={ctrl.inversionSpike}
        onSimulateMove={ctrl.simulateMove}
        onSimulateInversion={ctrl.simulateInversion}
        onReset={ctrl.resetDemo}
      />

      <PrivacyVaultModal
        open={privacyOpen}
        onClose={() => setPrivacyOpen(false)}
        locationTrackingEnabled={data.locationTrackingEnabled}
        promptPreview={data.sanitizedPromptPreview}
        onPrivacyChanged={() => void ctrl.reloadCurrentDashboard()}
      />

      <AuthModal
        open={authOpen}
        onClose={() => setAuthOpen(false)}
        onAuthenticated={() => void ctrl.reloadCurrentDashboard()}
      />

      <FamilyModeModal
        open={familyOpen}
        onClose={() => setFamilyOpen(false)}
        members={data.members}
        activeMemberId={ctrl.activeMemberId}
        currentCity={data.cityKey}
        onSelectMember={ctrl.selectFamilyMember}
        onMembersChanged={() => void ctrl.reloadCurrentDashboard()}
      />
    </div>
  );
}

export default App;
