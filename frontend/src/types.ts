export type PersonaType = 'ALL' | 'KID' | 'ADULT' | 'SENIOR';
export type Language = 'en' | 'hi' | 'kn' | 'ta' | 'mr' | 'bn';
export type DashboardTab = 'live' | 'history';

export interface CpcbStatus {
  aqi: number;
  category: string;
  categoryHi: string;
  colorHex: string;
  textColorHex: string;
  safetyVerdictEn: string;
  safetyVerdictHi: string;
  safeOutdoorWindowEn: string;
  safeOutdoorWindowHi: string;
  trafficLight: 'GO' | 'WAIT' | 'AVOID';
  grapStage: 'NORMAL' | 'STAGE_I' | 'STAGE_II' | 'STAGE_III' | 'STAGE_IV';
  grapAdvisoryEn: string;
  grapAdvisoryHi: string;
}

export interface Pollutants {
  pm25: number;
  pm10: number;
  no2: number;
  so2: number;
  co: number;
  o3: number;
}

export interface WeatherInfo {
  temperatureC: number;
  feelsLikeC: number;
  humidityPercent: number;
  windSpeedKmh: number;
  windDirection: string;
  conditionEn: string;
  conditionHi: string;
  iconKey: string;
  inversionRisk: 'HIGH' | 'MODERATE' | 'LOW';
  visibilityKm: number;
  sunriseIst: string;
  sunsetIst: string;
  source: string;
}

export interface LocationSearchResult {
  label: string;
  subLabel: string;
  cityKey: string;
  lat: number;
  lon: number;
  estimatedAqi?: number;
}

export interface HourlyForecast {
  hourLabel: string;
  hour24: number;
  predictedAqi: number;
  category: string;
  colorHex: string;
  trafficLight: 'GO' | 'WAIT' | 'AVOID';
  triggerNote: string;
}

export interface DailyHistoryPoint {
  dateLabel: string;
  dayName: string;
  avgAqi: number;
  peakAqi: number;
  category: string;
  colorHex: string;
  pm25Avg: number;
  tempAvgC: number;
  humidityAvg: number;
  pm25SavedUg: number;
  dominantTrigger: string;
  wellnessMood: string;
}

export interface FutureOutlook {
  dayLabel: string;
  dateLabel: string;
  projectedAqi: number;
  category: string;
  categoryHi: string;
  colorHex: string;
  trafficLight: 'GO' | 'WAIT' | 'AVOID';
  weatherSummaryEn: string;
  weatherSummaryHi: string;
  recommendationEn: string;
  recommendationHi: string;
  triggerReason: string;
  confidencePercent: number;
}

export interface MemberUiPreferences {
  seniorMode: boolean;
  lang: Language;
  activeTab: DashboardTab;
  commuteKm: number;
  compactMap: boolean;
  preferredCity?: string;
}

export interface FamilyMember {
  id: number;
  personaType: 'SENIOR' | 'ADULT' | 'KID';
  anonymizedCode: string;
  displayName: string;
  age: number;
  healthConditions: string;
  sensitivityMultiplier: number;
  uiPreferences: MemberUiPreferences;
}

export interface Hotspot {
  id: number;
  cityKey: string;
  stationName: string;
  gridId: string;
  lat: number;
  lon: number;
  aqi: number;
  pm25: number;
  pm10: number;
  dominantTrigger: string;
  isHazardPin: boolean;
  expiresAt?: string;
}

export interface RouteSegment {
  label: string;
  type: 'POLLUTED' | 'SAFE';
  estimatedAqi: number;
  coordinates: [number, number][];
}

export interface ActionItem {
  id: number;
  personaType: string;
  titleEn: string;
  titleHi: string;
  descriptionEn: string;
  descriptionHi: string;
  category: string;
  priority: number;
  status: 'PENDING' | 'COMPLETED' | 'DISMISSED';
  estimatedPm25SavedUg: number;
  estimatedCo2SavedG: number;
  grapStage: string;
  triggerReason: string;
}

export interface WellnessCheckin {
  id: number;
  memberId?: number;
  mood: 'FRESH' | 'MILD_IRRITATION' | 'BREATHLESS';
  notes?: string;
  aqiAtCheckin: number;
  createdAt: string;
}

export interface FilterEquipment {
  id: number;
  equipmentType: 'N95_MASK' | 'HEPA_PURIFIER';
  label: string;
  totalCapacityHours: number;
  usedHours: number;
  remainingPercent: number;
}

export interface CityPreset {
  key: string;
  name: string;
  zoneLabel: string;
  lat: number;
  lon: number;
  currentAqi: number;
}

export interface DashboardData {
  isDemoMode: boolean;
  aiEngineMode: 'GEMINI_LIVE' | 'SMART_RULE_SIMULATOR';
  householdCode: string;
  familyName: string;
  cityKey: string;
  cityName: string;
  resolvedLocationLabel: string;
  usingLiveGps: boolean;
  activeLat: number;
  activeLon: number;
  homeGridId: string;
  locationTrackingEnabled: boolean;
  pm25SavedTotalUg: number;
  co2SavedTotalG: number;
  pm25InhaledBaselineUg: number;
  weather: WeatherInfo;
  status: CpcbStatus;
  pollutants: Pollutants;
  forecast12h: HourlyForecast[];
  history7d: DailyHistoryPoint[];
  futureOutlook3d: FutureOutlook[];
  members: FamilyMember[];
  hotspots: Hotspot[];
  routes: RouteSegment[];
  actions: ActionItem[];
  recentCheckins: WellnessCheckin[];
  filters: FilterEquipment[];
  cities: CityPreset[];
  sanitizedPromptPreview: Record<string, unknown>;
}

export interface TelemetryEvaluateResponse {
  gridId: string;
  fuzzedLat: number;
  fuzzedLon: number;
  aqi: number;
  category: string;
  grapStage: string;
  interceptionTriggered: boolean;
  predictiveSpikeTriggered: boolean;
  alertTitleEn: string;
  alertTitleHi: string;
  alertMessageEn: string;
  alertMessageHi: string;
  nearbyHotspots: Hotspot[];
  suggestedRoutes: RouteSegment[];
  updatedActions: ActionItem[];
}

export interface SseAlertPayload {
  alertType: 'MOVING_INTERCEPTION' | 'INVERSION_SPIKE';
  aqi: number;
  grapStage: string;
  titleEn: string;
  titleHi: string;
  messageEn: string;
  messageHi: string;
  timestamp: string;
}
