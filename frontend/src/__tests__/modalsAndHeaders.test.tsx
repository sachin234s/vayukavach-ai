import { createRef } from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { AuthModal } from '../components/AuthModal';
import { DemoSimulatorBar } from '../components/DemoSimulatorBar';
import { FamilyModeBar } from '../components/FamilyModeBar';
import { FamilyModeModal } from '../components/FamilyModeModal';
import { HistoryOutlookView } from '../components/HistoryOutlookView';
import { NavbarHeader } from '../components/NavbarHeader';
import { PrivacyVaultModal } from '../components/PrivacyVaultModal';
import { SseAlertBanner } from '../components/SseAlertBanner';
import { WeatherHeader } from '../components/WeatherHeader';
import { FamilyMember, WeatherInfo } from '../types';

const SAMPLE_WEATHER: WeatherInfo = {
  temperatureC: 18.2,
  feelsLikeC: 17.4,
  humidityPercent: 68,
  windSpeedKmh: 4.6,
  windDirection: 'NW',
  conditionEn: 'Dense Winter Smog',
  conditionHi: 'घना सर्दी का स्मॉग',
  iconKey: 'haze',
  inversionRisk: 'HIGH',
  visibilityKm: 1.5,
  sunriseIst: '06:53 AM',
  sunsetIst: '05:25 PM',
  source: 'INDIAN_SEASONAL_SIMULATOR'
};

const SAMPLE_MEMBER: FamilyMember = {
  id: 1,
  personaType: 'SENIOR',
  anonymizedCode: 'Member_A: Senior_72',
  displayName: 'Dada Ji (72)',
  age: 72,
  healthConditions: 'Asthma',
  sensitivityMultiplier: 1.45,
  uiPreferences: {
    seniorMode: true,
    lang: 'hi',
    activeTab: 'live',
    commuteKm: 2,
    compactMap: false,
    preferredCity: 'DELHI'
  }
};

describe('headers, views, and accessible modals', () => {
  it('renders WeatherHeader, NavbarHeader, and FamilyModeBar interactive controls', () => {
    const onSelectMember = vi.fn();
    const onSelectTab = vi.fn();
    const onToggleSenior = vi.fn();
    const onSelectCity = vi.fn();

    render(
      <>
        <WeatherHeader
          weather={SAMPLE_WEATHER}
          resolvedLocationLabel="Delhi (Anand Vihar)"
          usingLiveGps={true}
          lang="en"
        />
        <NavbarHeader
          isDemoMode={true}
          familyName="Sharma Family"
          homeGridId="DEL_2865_7731"
          city="DELHI"
          cities={[
            {
              key: 'DELHI',
              name: 'Delhi',
              zoneLabel: 'Anand Vihar',
              lat: 28.6469,
              lon: 77.3164,
              currentAqi: 386
            }
          ]}
          seniorMode={false}
          lang="en"
          isLoggedIn={false}
          searchQuery=""
          searchResults={[]}
          searchOpen={false}
          onCloseSearch={vi.fn()}
          onSearchFocus={vi.fn()}
          onSearchChange={vi.fn()}
          onSelectSearchResult={vi.fn()}
          onRequestGps={vi.fn()}
          onSelectCity={onSelectCity}
          onToggleSenior={onToggleSenior}
          onChangeLang={vi.fn()}
          onOpenPrivacy={vi.fn()}
          onOpenAuth={vi.fn()}
          onSignOut={vi.fn()}
        />
        <FamilyModeBar
          members={[SAMPLE_MEMBER]}
          activeMemberId={1}
          activeTab="live"
          lang="en"
          onSelectMember={onSelectMember}
          onOpenFamilyModal={vi.fn()}
          onSelectTab={onSelectTab}
        />
      </>
    );

    expect(screen.getByText('18°C')).toBeInTheDocument();
    expect(screen.getByText('Live GPS • 300m Grid')).toBeInTheDocument();
    fireEvent.click(screen.getByText('Senior View'));
    expect(onToggleSenior).toHaveBeenCalledTimes(1);
    fireEvent.click(screen.getByText('All Family'));
    expect(onSelectMember).toHaveBeenCalledWith(null);
    fireEvent.click(screen.getByText('7-Day History & 3-Day Outlook'));
    expect(onSelectTab).toHaveBeenCalledWith('history');
  });

  it('renders HistoryOutlookView, SseAlertBanner, and DemoSimulatorBar actions', () => {
    const onDismiss = vi.fn();
    const onSpeak = vi.fn();
    const onReset = vi.fn();

    render(
      <>
        <SseAlertBanner
          alert={{
            alertType: 'INVERSION_SPIKE',
            aqi: 488,
            grapStage: 'STAGE_IV',
            titleEn: '7 PM Thermal Inversion Alert',
            titleHi: 'चेतावनी',
            messageEn: 'Seal doors with damp cloth.',
            messageHi: 'दरवाज़े बंद करें।',
            timestamp: '2026-11-27T18:00:00Z'
          }}
          lang="en"
          onDismiss={onDismiss}
        />
        <HistoryOutlookView
          resolvedLocationLabel="Delhi (Anand Vihar)"
          pm25SavedTotalUg={142.5}
          history7d={[
            {
              dateLabel: '27 Nov',
              dayName: 'Today',
              avgAqi: 386,
              peakAqi: 440,
              category: 'Very Poor',
              colorHex: '#DC2626',
              pm25Avg: 230,
              tempAvgC: 18,
              humidityAvg: 68,
              pm25SavedUg: 25,
              dominantTrigger: 'Inversion',
              wellnessMood: 'FRESH'
            }
          ]}
          futureOutlook3d={[
            {
              dayLabel: 'Tomorrow',
              dateLabel: '28 Nov',
              projectedAqi: 420,
              category: 'Severe',
              categoryHi: 'गंभीर',
              colorHex: '#881337',
              trafficLight: 'AVOID',
              weatherSummaryEn: '17°C Calm',
              weatherSummaryHi: '17°C',
              recommendationEn: 'Stay indoors.',
              recommendationHi: 'घर में रहें।',
              triggerReason: 'Fog & Inversion',
              confidencePercent: 86
            }
          ]}
          targetAudienceLabel="Dada Ji (72)"
          lang="en"
          onSpeak={onSpeak}
        />
        <DemoSimulatorBar
          lang="en"
          busyAction={false}
          simulatingMove={true}
          inversionSpike={false}
          onSimulateMove={vi.fn()}
          onSimulateInversion={vi.fn()}
          onReset={onReset}
        />
      </>
    );

    expect(screen.getByRole('alert')).toBeInTheDocument();
    fireEvent.click(screen.getByText('Dismiss'));
    expect(onDismiss).toHaveBeenCalledTimes(1);
    fireEvent.click(screen.getByText('Listen'));
    expect(onSpeak).toHaveBeenCalledTimes(1);
    fireEvent.click(screen.getByText('Reset'));
    expect(onReset).toHaveBeenCalledTimes(1);
    expect(createRef<HTMLDivElement>().current).toBeNull();
  });

  it('closes AuthModal, FamilyModeModal, and PrivacyVaultModal via Escape key and exposes dialog ARIA', () => {
    const closeAuth = vi.fn();
    const closeFamily = vi.fn();
    const closePrivacy = vi.fn();

    render(
      <>
        <AuthModal open={true} onClose={closeAuth} onAuthenticated={vi.fn()} />
        <FamilyModeModal
          open={true}
          onClose={closeFamily}
          members={[SAMPLE_MEMBER]}
          activeMemberId={1}
          currentCity="DELHI"
          onSelectMember={vi.fn()}
          onMembersChanged={vi.fn()}
        />
        <PrivacyVaultModal
          open={true}
          onClose={closePrivacy}
          locationTrackingEnabled={true}
          promptPreview={{ dpdpCompliance: 'PII_STRIPPED', cpcbAqi: 386 }}
          onPrivacyChanged={vi.fn()}
        />
      </>
    );

    expect(screen.getAllByRole('dialog')).toHaveLength(3);
    expect(screen.getByLabelText('Email address')).toBeInTheDocument();
    expect(screen.getByLabelText('Member display name')).toBeInTheDocument();
    expect(screen.getByText(/PII_STRIPPED/)).toBeInTheDocument();

    fireEvent.keyDown(document, { key: 'Escape' });
    expect(closeAuth).toHaveBeenCalledTimes(1);
    expect(closeFamily).toHaveBeenCalledTimes(1);
    expect(closePrivacy).toHaveBeenCalledTimes(1);
  });
});
