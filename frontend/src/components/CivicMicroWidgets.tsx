import { TrainFront } from 'lucide-react';
import { FilterEquipment } from '../types';
import { computeCommuteImpact } from '../utils/uiHelpers';

interface Props {
  commuteKm: number;
  currentAqi: number;
  filters: FilterEquipment[];
  busyAction: boolean;
  onChangeCommuteKm: (km: number) => void;
  onUpdateFilter: (equipmentId: number, resetReplaced: boolean) => void;
}

/**
 * Interactive civic micro-widgets comparing Two-Wheeler vs AC Metro exposure and tracking N95/HEPA filter wear.
 */
export function CivicMicroWidgets({
  commuteKm,
  currentAqi,
  filters,
  busyAction,
  onChangeCommuteKm,
  onUpdateFilter
}: Props) {
  const impact = computeCommuteImpact(commuteKm, currentAqi);

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-1">
      <div className="p-4 rounded-2xl bg-white/5 border border-white/10 space-y-2.5">
        <div className="flex items-center justify-between">
          <span className="text-xs font-bold text-sky-300 flex items-center gap-1.5">
            <TrainFront className="w-4 h-4" />
            Choice Impact: Two-Wheeler vs AC Metro
          </span>
          <span className="text-xs font-mono text-slate-300">{commuteKm} km</span>
        </div>
        <input
          type="range"
          min={2}
          max={30}
          value={commuteKm}
          onChange={(e) => onChangeCommuteKm(Number(e.target.value))}
          aria-label="Commute distance in km"
          className="w-full accent-emerald-400 cursor-pointer"
        />
        <div className="flex items-center justify-between text-xs">
          <span className="text-rose-300">Scooter: {impact.scooterPm25Ug} µg PM2.5</span>
          <span className="text-emerald-300 font-bold">
            Metro saves {impact.pm25SavedUg} µg &amp; {impact.co2SavedG}g CO2
          </span>
        </div>
      </div>

      <div className="p-4 rounded-2xl bg-white/5 border border-white/10 space-y-2.5">
        <span className="text-xs font-bold text-emerald-300 block">
          Smart N95 &amp; HEPA Filter Lifespan
        </span>
        {filters.map((f) => (
          <div key={f.id} className="space-y-1">
            <div className="flex items-center justify-between text-xs">
              <span className="text-slate-200 truncate">{f.label}</span>
              <div className="flex items-center gap-1.5 shrink-0">
                <span className="text-slate-400">{Math.round(f.remainingPercent)}% left</span>
                <button
                  type="button"
                  disabled={busyAction}
                  onClick={() => onUpdateFilter(f.id, false)}
                  className="px-2 py-0.5 rounded-lg bg-white/10 hover:bg-white/20 text-[11px]"
                >
                  +4h
                </button>
                <button
                  type="button"
                  disabled={busyAction}
                  onClick={() => onUpdateFilter(f.id, true)}
                  className="px-2 py-0.5 rounded-lg bg-emerald-500/20 hover:bg-emerald-500/30 text-emerald-300 text-[11px]"
                >
                  Reset
                </button>
              </div>
            </div>
            <div className="h-2 rounded-full bg-slate-900 overflow-hidden">
              <div
                className={`h-full rounded-full ${f.remainingPercent < 25 ? 'bg-rose-500' : 'bg-emerald-400'}`}
                style={{ width: `${Math.max(4, f.remainingPercent)}%` }}
              />
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
