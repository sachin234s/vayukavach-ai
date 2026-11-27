import { History, UserPlus, Wind } from 'lucide-react';
import { getUiText } from '../i18n';
import { DashboardTab, FamilyMember, Language } from '../types';

interface Props {
  members: FamilyMember[];
  activeMemberId: number | null;
  activeTab: DashboardTab;
  lang: Language;
  onSelectMember: (member: FamilyMember | null) => void;
  onOpenFamilyModal: () => void;
  onSelectTab: (tab: DashboardTab) => void;
}

/**
 * Multi-generational family profile switcher and Live / History view tab bar.
 */
export function FamilyModeBar({
  members,
  activeMemberId,
  activeTab,
  lang,
  onSelectMember,
  onOpenFamilyModal,
  onSelectTab
}: Props) {
  const ui = getUiText(lang);

  return (
    <div className="pt-2.5 border-t border-white/10 flex flex-wrap items-center justify-between gap-3">
      <div className="flex flex-wrap items-center gap-1.5">
        <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400 mr-1">
          Family Mode:
        </span>
        <button
          type="button"
          onClick={() => onSelectMember(null)}
          className={`min-h-[38px] px-3 rounded-xl text-xs font-bold transition ${
            activeMemberId === null
              ? 'bg-white text-slate-950 shadow'
              : 'bg-white/5 text-slate-300 hover:bg-white/10'
          }`}
        >
          {ui.allFamily}
        </button>

        {members.map((m) => (
          <button
            type="button"
            key={m.id}
            onClick={() => onSelectMember(m)}
            className={`min-h-[38px] px-3 rounded-xl text-xs font-bold transition flex items-center gap-1.5 ${
              activeMemberId === m.id
                ? 'bg-sky-400 text-slate-950 shadow'
                : 'bg-white/5 text-slate-300 hover:bg-white/10'
            }`}
          >
            <span>{m.displayName}</span>
            <span className="text-[10px] opacity-75">
              {m.uiPreferences.seniorMode ? '• Easy' : ''}
            </span>
          </button>
        ))}

        <button
          type="button"
          onClick={onOpenFamilyModal}
          className="min-h-[38px] px-3 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 border border-emerald-500/30 text-emerald-300 text-xs font-bold flex items-center gap-1"
        >
          <UserPlus className="w-3.5 h-3.5" />
          {ui.addManage}
        </button>
      </div>

      <div className="flex items-center bg-slate-900/90 p-1 rounded-2xl border border-white/10">
        <button
          type="button"
          onClick={() => onSelectTab('live')}
          className={`min-h-[38px] px-3.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition ${
            activeTab === 'live'
              ? 'bg-white text-slate-950 shadow'
              : 'text-slate-300 hover:text-white'
          }`}
        >
          <Wind className="w-3.5 h-3.5" />
          {ui.liveShieldTab}
        </button>
        <button
          type="button"
          onClick={() => onSelectTab('history')}
          className={`min-h-[38px] px-3.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition ${
            activeTab === 'history'
              ? 'bg-white text-slate-950 shadow'
              : 'text-slate-300 hover:text-white'
          }`}
        >
          <History className="w-3.5 h-3.5" />
          {ui.historyTab}
        </button>
      </div>
    </div>
  );
}
