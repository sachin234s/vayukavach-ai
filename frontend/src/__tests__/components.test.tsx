import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { CivicMicroWidgets } from '../components/CivicMicroWidgets';
import { Forecast12hCard } from '../components/Forecast12hCard';
import { HeroAqiCard } from '../components/HeroAqiCard';
import { SmartActionsPanel } from '../components/SmartActionsPanel';
import { WellnessCheckinCard } from '../components/WellnessCheckinCard';
import { ActionItem, CpcbStatus, FilterEquipment, HourlyForecast, Pollutants } from '../types';

const STATUS: CpcbStatus = {
  aqi: 386,
  category: 'Very Poor',
  categoryHi: 'बहुत खराब',
  colorHex: '#DC2626',
  textColorHex: '#FFFFFF',
  safetyVerdictEn: 'Severe respiratory risk.',
  safetyVerdictHi: 'सांस का गंभीर जोखिम।',
  safeOutdoorWindowEn: 'Best outdoor window: 1:30 PM – 3:00 PM',
  safeOutdoorWindowHi: 'दोपहर 1:30 – 3:00 बजे',
  trafficLight: 'AVOID',
  grapStage: 'STAGE_II',
  grapAdvisoryEn: 'GRAP Stage II (Very Poor)',
  grapAdvisoryHi: 'GRAP चरण II'
};

const POLLUTANTS: Pollutants = { pm25: 232, pm10: 419, no2: 74, so2: 22, co: 2.4, o3: 38 };

describe('VayuKavach core components', () => {
  it('renders HeroAqiCard with CPCB score, GRAP stage, and 6 pollutant chips', () => {
    render(<HeroAqiCard status={STATUS} pollutants={POLLUTANTS} lang="en" />);
    expect(screen.getByText('386')).toBeInTheDocument();
    expect(screen.getByText('GRAP Stage II')).toBeInTheDocument();
    expect(screen.getByText('PM2.5')).toBeInTheDocument();
    expect(screen.getByText('232 µg/m³')).toBeInTheDocument();
  });

  it('switches Forecast12hCard to GO / WAIT / AVOID traffic pills in senior mode', () => {
    const slots: HourlyForecast[] = [
      {
        hourLabel: '14:00',
        hour24: 14,
        predictedAqi: 180,
        category: 'Moderately Polluted',
        colorHex: '#D97706',
        trafficLight: 'WAIT',
        triggerNote: 'Solar mixing'
      }
    ];
    render(<Forecast12hCard forecast12h={slots} seniorMode={true} lang="en" />);
    expect(screen.getByText('WAIT')).toBeInTheDocument();
    expect(screen.getByText('Next 12 Hours: GO / WAIT / AVOID')).toBeInTheDocument();
  });

  it('triggers action completion and TTS readout handlers in SmartActionsPanel', () => {
    const onToggleDone = vi.fn();
    const onSpeak = vi.fn();
    const onRefresh = vi.fn();
    const actions: ActionItem[] = [
      {
        id: 7,
        personaType: 'ADULT',
        titleEn: 'Switch to AC Metro',
        titleHi: 'मेट्रो चुनें',
        descriptionEn: 'Avoid scooter idling in smog',
        descriptionHi: 'धुएं से बचें',
        category: 'COMMUTE_SWITCH',
        priority: 1,
        status: 'PENDING',
        estimatedPm25SavedUg: 68,
        estimatedCo2SavedG: 1420,
        grapStage: 'STAGE_II',
        triggerReason: 'Traffic Bottleneck'
      }
    ];

    render(
      <SmartActionsPanel
        actions={actions}
        aiEngineMode="GEMINI_LIVE"
        pm25SavedTotalUg={142.5}
        co2SavedTotalG={1850}
        lang="en"
        busyAction={false}
        onRefresh={onRefresh}
        onToggleDone={onToggleDone}
        onSpeak={onSpeak}
      />
    );

    expect(screen.getByText('Gemini Live')).toBeInTheDocument();
    fireEvent.click(screen.getByText('Done ✓'));
    expect(onToggleDone).toHaveBeenCalledWith(7, 'PENDING');
    fireEvent.click(screen.getByLabelText('Read remedy aloud'));
    expect(onSpeak).toHaveBeenCalledTimes(1);
  });

  it('invokes mood check-in and commute/filter callbacks', () => {
    const onCheckin = vi.fn();
    render(
      <WellnessCheckinCard recentCheckins={[]} lang="en" busyAction={false} onCheckin={onCheckin} />
    );
    fireEvent.click(screen.getByText('Mild Irritation'));
    expect(onCheckin).toHaveBeenCalledWith('MILD_IRRITATION');

    const onChangeCommuteKm = vi.fn();
    const onUpdateFilter = vi.fn();
    const filters: FilterEquipment[] = [
      {
        id: 3,
        equipmentType: 'N95_MASK',
        label: 'Personal N95',
        totalCapacityHours: 40,
        usedHours: 20,
        remainingPercent: 50
      }
    ];
    render(
      <CivicMicroWidgets
        commuteKm={12}
        currentAqi={250}
        filters={filters}
        busyAction={false}
        onChangeCommuteKm={onChangeCommuteKm}
        onUpdateFilter={onUpdateFilter}
      />
    );
    fireEvent.click(screen.getByText('+4h'));
    expect(onUpdateFilter).toHaveBeenCalledWith(3, false);
  });
});
