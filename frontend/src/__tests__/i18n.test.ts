import { describe, expect, it } from 'vitest';
import {
  SUPPORTED_LANGUAGES,
  getSpeechLang,
  getUiText,
  translateAction,
  translateAlert,
  translateCpcb
} from '../i18n';
import { ActionItem, CpcbStatus, Language, SseAlertPayload } from '../types';

const SAMPLE_STATUS: CpcbStatus = {
  aqi: 386,
  category: 'Very Poor',
  categoryHi: 'बहुत खराब',
  colorHex: '#DC2626',
  textColorHex: '#FFFFFF',
  safetyVerdictEn: 'Severe risk',
  safetyVerdictHi: 'गंभीर जोखिम',
  safeOutdoorWindowEn: '1:30 PM - 3:00 PM',
  safeOutdoorWindowHi: 'दोपहर 1:30 - 3:00',
  trafficLight: 'AVOID',
  grapStage: 'STAGE_II',
  grapAdvisoryEn: 'GRAP Stage II',
  grapAdvisoryHi: 'GRAP चरण II'
};

describe('i18n localization across 6 Indian languages', () => {
  it('provides full dictionary and speech codes for all 6 supported languages', () => {
    expect(SUPPORTED_LANGUAGES).toHaveLength(6);
    for (const { code, speechLang } of SUPPORTED_LANGUAGES) {
      const ui = getUiText(code);
      expect(ui.searchPlaceholder.length).toBeGreaterThan(5);
      expect(ui.top3Actions.length).toBeGreaterThan(3);
      expect(getSpeechLang(code)).toBe(speechLang);
    }
  });

  it('translates CPCB status, actions, and SSE alerts into every supported language', () => {
    const action: ActionItem = {
      id: 1,
      personaType: 'SENIOR',
      titleEn: 'Damp Cloth Draft-Stopper',
      titleHi: 'गीला कपड़ा',
      descriptionEn: 'Seal door gaps',
      descriptionHi: 'दरवाज़े बंद करें',
      category: 'INDOOR_SHIELD',
      priority: 1,
      status: 'PENDING',
      estimatedPm25SavedUg: 42,
      estimatedCo2SavedG: 0,
      grapStage: 'STAGE_II',
      triggerReason: 'Inversion'
    };

    const alert: SseAlertPayload = {
      alertType: 'MOVING_INTERCEPTION',
      aqi: 412,
      grapStage: 'STAGE_III',
      titleEn: 'Smog Hotspot Ahead',
      titleHi: 'आगे स्मॉग हॉटस्पॉट',
      messageEn: 'Reroute now',
      messageHi: 'रूट बदलें',
      timestamp: '2026-11-27T12:00:00Z'
    };

    const langs: Language[] = ['en', 'hi', 'kn', 'ta', 'mr', 'bn'];
    for (const lang of langs) {
      const cpcb = translateCpcb(SAMPLE_STATUS, lang);
      const act = translateAction(action, lang);
      const translatedAlert = translateAlert(alert, lang);

      expect(cpcb.category.length).toBeGreaterThan(1);
      expect(act.title.length).toBeGreaterThan(3);
      expect(translatedAlert.title.length).toBeGreaterThan(3);
    }
  });
});
