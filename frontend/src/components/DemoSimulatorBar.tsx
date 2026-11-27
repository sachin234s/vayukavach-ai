import { AlertTriangle, Navigation } from 'lucide-react';
import { getUiText } from '../i18n';
import { Language } from '../types';

interface Props {
  lang: Language;
  busyAction: boolean;
  simulatingMove: boolean;
  inversionSpike: boolean;
  onSimulateMove: () => void;
  onSimulateInversion: () => void;
  onReset: () => void;
}

/**
 * Floating demo control pill allowing instant evaluation of moving smog interception and 7 PM inversion spikes.
 */
export function DemoSimulatorBar({
  lang,
  busyAction,
  simulatingMove,
  inversionSpike,
  onSimulateMove,
  onSimulateInversion,
  onReset
}: Props) {
  const ui = getUiText(lang);

  return (
    <div className="fixed bottom-4 inset-x-0 z-[800] flex justify-center px-4 pointer-events-none">
      <div className="pointer-events-auto glass-card rounded-full px-3 py-2 flex flex-wrap items-center justify-center gap-2 border border-sky-400/30 shadow-2xl">
        <span className="text-xs font-bold text-sky-300 px-2 hidden sm:inline">
          Live Demo Simulator:
        </span>
        <button
          type="button"
          disabled={busyAction}
          onClick={onSimulateMove}
          className="min-h-[44px] px-4 rounded-full bg-rose-500 hover:bg-rose-400 text-white text-xs font-bold flex items-center gap-1.5 transition"
        >
          <Navigation className="w-3.5 h-3.5" />
          {ui.simMoveBtn}
        </button>
        <button
          type="button"
          disabled={busyAction}
          onClick={onSimulateInversion}
          className="min-h-[44px] px-4 rounded-full bg-amber-400 hover:bg-amber-300 text-slate-950 text-xs font-bold flex items-center gap-1.5 transition"
        >
          <AlertTriangle className="w-3.5 h-3.5" />
          {ui.simInversionBtn}
        </button>
        {(simulatingMove || inversionSpike) && (
          <button
            type="button"
            disabled={busyAction}
            onClick={onReset}
            className="min-h-[44px] px-3.5 rounded-full bg-white/10 hover:bg-white/20 text-xs font-semibold"
          >
            Reset
          </button>
        )}
      </div>
    </div>
  );
}
