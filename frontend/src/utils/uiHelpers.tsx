import React from 'react';
import { Cloud, CloudFog, CloudSun, Sun } from 'lucide-react';
import { Pollutants } from '../types';

export interface CommuteImpact {
  scooterPm25Ug: number;
  metroPm25Ug: number;
  pm25SavedUg: number;
  co2SavedG: number;
}

export interface PollutantBadge {
  label: string;
  value: string;
}

/**
 * Selects an atmospheric icon matching the Open-Meteo or seasonal weather icon key.
 */
export function renderWeatherIcon(iconKey: string): React.ReactElement {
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

/**
 * Computes PM2.5 inhalation and CO2 savings when switching a commute from two-wheeler to AC Metro.
 */
export function computeCommuteImpact(commuteKm: number, currentAqi: number): CommuteImpact {
  const scooterPm25Ug = Math.round(commuteKm * 7.8 * (currentAqi / 250));
  const metroPm25Ug = Math.round(scooterPm25Ug * 0.22);
  return {
    scooterPm25Ug,
    metroPm25Ug,
    pm25SavedUg: scooterPm25Ug - metroPm25Ug,
    co2SavedG: Math.round(commuteKm * 92)
  };
}

/**
 * Returns Tailwind classes for Senior Easy View GO / WAIT / AVOID traffic-light pills.
 */
export function trafficBadgeClass(trafficLight: string): string {
  if (trafficLight === 'GO') {
    return 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40';
  }
  if (trafficLight === 'WAIT') {
    return 'bg-amber-500/20 text-amber-300 border-amber-500/40';
  }
  return 'bg-rose-500/20 text-rose-300 border-rose-500/40';
}

/**
 * Formats the 6 regulated CPCB pollutants for the Hero Card breakdown strip.
 */
export function buildPollutantMetrics(pollutants: Pollutants): PollutantBadge[] {
  return [
    { label: 'PM2.5', value: `${Math.round(pollutants.pm25)} µg/m³` },
    { label: 'PM10', value: `${Math.round(pollutants.pm10)} µg/m³` },
    { label: 'NO2', value: `${Math.round(pollutants.no2)} µg/m³` },
    { label: 'SO2', value: `${Math.round(pollutants.so2)} µg/m³` },
    { label: 'CO', value: `${pollutants.co.toFixed(1)} mg/m³` },
    { label: 'O3', value: `${Math.round(pollutants.o3)} µg/m³` }
  ];
}
