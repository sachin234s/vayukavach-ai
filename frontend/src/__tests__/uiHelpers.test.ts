import { describe, expect, it } from 'vitest';
import { buildPollutantMetrics, computeCommuteImpact, trafficBadgeClass } from '../utils/uiHelpers';

describe('uiHelpers', () => {
  it('computes commute PM2.5 and CO2 savings accurately', () => {
    const impact = computeCommuteImpact(10, 250);
    expect(impact.scooterPm25Ug).toBe(78);
    expect(impact.metroPm25Ug).toBe(17);
    expect(impact.pm25SavedUg).toBe(61);
    expect(impact.co2SavedG).toBe(920);
  });

  it('maps GO, WAIT, and AVOID traffic lights to distinct badge styles', () => {
    expect(trafficBadgeClass('GO')).toContain('emerald');
    expect(trafficBadgeClass('WAIT')).toContain('amber');
    expect(trafficBadgeClass('AVOID')).toContain('rose');
  });

  it('formats all 6 CPCB regulated pollutants with units', () => {
    const metrics = buildPollutantMetrics({
      pm25: 192.4,
      pm10: 320.2,
      no2: 64.1,
      so2: 18.8,
      co: 2.34,
      o3: 41.2
    });
    expect(metrics).toHaveLength(6);
    expect(metrics[0]).toEqual({ label: 'PM2.5', value: '192 µg/m³' });
    expect(metrics[4]).toEqual({ label: 'CO', value: '2.3 mg/m³' });
  });
});
