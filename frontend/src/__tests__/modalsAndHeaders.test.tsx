import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { AuthModal } from '../components/AuthModal';
import { FamilyModeBar } from '../components/FamilyModeBar';
import { FamilyModeModal } from '../components/FamilyModeModal';
import { PrivacyVaultModal } from '../components/PrivacyVaultModal';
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

describe('headers and accessible modals', () => {
  it('renders WeatherHeader telemetry and FamilyModeBar switcher controls', () => {
    const onSelectMember = vi.fn();
    const onOpenFamilyModal = vi.fn();
    const onSelectTab = vi.fn();

    render(
      <>
        <WeatherHeader
          weather={SAMPLE_WEATHER}
          resolvedLocationLabel="Delhi (Anand Vihar)"
          usingLiveGps={true}
          lang="en"
        />
        <FamilyModeBar
          members={[SAMPLE_MEMBER]}
          activeMemberId={1}
          activeTab="live"
          lang="en"
          onSelectMember={onSelectMember}
          onOpenFamilyModal={onOpenFamilyModal}
          onSelectTab={onSelectTab}
        />
      </>
    );

    expect(screen.getByText('18°C')).toBeInTheDocument();
    expect(screen.getByText('Live GPS • 300m Grid')).toBeInTheDocument();
    fireEvent.click(screen.getByText('All Family'));
    expect(onSelectMember).toHaveBeenCalledWith(null);
    fireEvent.click(screen.getByText('7-Day History & 3-Day Outlook'));
    expect(onSelectTab).toHaveBeenCalledWith('history');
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
    expect(screen.getByText(/PII_STRIPPED/)).toBeInTheDocument();

    fireEvent.keyDown(document, { key: 'Escape' });
    expect(closeAuth).toHaveBeenCalledTimes(1);
    expect(closeFamily).toHaveBeenCalledTimes(1);
    expect(closePrivacy).toHaveBeenCalledTimes(1);
  });
});
