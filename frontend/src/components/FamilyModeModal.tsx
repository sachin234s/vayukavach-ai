import React, { useState } from 'react';
import { Trash2, UserPlus, Users, X } from 'lucide-react';
import { api } from '../api';
import { useEscapeKey } from '../hooks/useEscapeKey';
import { SUPPORTED_LANGUAGES } from '../i18n';
import { FamilyMember, Language, MemberUiPreferences } from '../types';

interface Props {
  open: boolean;
  onClose: () => void;
  members: FamilyMember[];
  activeMemberId: number | null;
  currentCity: string;
  onSelectMember: (member: FamilyMember | null) => void;
  onMembersChanged: () => void;
}

export const FamilyModeModal: React.FC<Props> = ({
  open,
  onClose,
  members,
  activeMemberId,
  currentCity,
  onSelectMember,
  onMembersChanged
}) => {
  useEscapeKey(open, onClose);
  const [displayName, setDisplayName] = useState('');
  const [age, setAge] = useState(34);
  const [personaType, setPersonaType] = useState<'KID' | 'ADULT' | 'SENIOR'>('ADULT');
  const [healthConditions, setHealthConditions] = useState('');
  const [seniorMode, setSeniorMode] = useState(false);
  const [lang, setLang] = useState<Language>('en');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (!open) return null;

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!displayName.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const uiPreferences: MemberUiPreferences = {
        seniorMode,
        lang,
        activeTab: 'live',
        commuteKm: personaType === 'ADULT' ? 12 : 4,
        compactMap: false,
        preferredCity: currentCity
      };
      const created = await api.addFamilyMember({
        displayName,
        age,
        personaType,
        healthConditions,
        uiPreferences
      });
      setDisplayName('');
      setHealthConditions('');
      onMembersChanged();
      onSelectMember(created);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to add member');
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async (id: number) => {
    setBusy(true);
    setError(null);
    try {
      await api.deleteFamilyMember(id);
      if (activeMemberId === id) {
        onSelectMember(null);
      }
      onMembersChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Cannot remove member');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="family-modal-title"
      className="fixed inset-0 z-[1000] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
    >
      <div className="glass-card w-full max-w-2xl rounded-3xl p-6 max-h-[90vh] overflow-y-auto text-slate-100">
        <div className="flex items-center justify-between pb-4 border-b border-white/10">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-2xl bg-sky-500/15 text-sky-400">
              <Users className="w-6 h-6" />
            </div>
            <div>
              <h2 id="family-modal-title" className="text-lg font-bold">
                Family Mode &amp; Per-Member Layout
              </h2>
              <p className="text-xs text-slate-400">
                Each member keeps their own UI view (Senior Mode, Language, Tab, Commute) &amp;
                AES-256 encrypted health profile.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close family mode modal"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-white/5 hover:bg-white/10"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Existing Members */}
        <div className="space-y-2.5 mt-4">
          {members.map((m) => {
            const isSelected = activeMemberId === m.id;
            return (
              <div
                key={m.id}
                className={`p-3.5 rounded-2xl border flex flex-wrap items-center justify-between gap-3 ${
                  isSelected ? 'bg-sky-500/15 border-sky-400/50' : 'bg-white/5 border-white/10'
                }`}
              >
                <div className="space-y-0.5">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-sm text-white">{m.displayName}</span>
                    <span className="text-[11px] px-2 py-0.5 rounded-full bg-white/10 font-mono">
                      {m.personaType}
                    </span>
                    <span className="text-[11px] px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300">
                      {m.uiPreferences.seniorMode ? 'Easy View' : 'Standard'} •{' '}
                      {m.uiPreferences.lang.toUpperCase()}
                    </span>
                  </div>
                  <p className="text-xs text-slate-400">{m.healthConditions}</p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    onClick={() => {
                      onSelectMember(m);
                      onClose();
                    }}
                    className="min-h-[40px] px-3 rounded-xl bg-white text-slate-950 font-bold text-xs hover:bg-sky-200"
                  >
                    Switch UI Profile
                  </button>
                  {members.length > 1 && (
                    <button
                      disabled={busy}
                      onClick={() => handleDelete(m.id)}
                      aria-label={`Remove ${m.displayName}`}
                      className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bg-rose-500/20 hover:bg-rose-500/35 text-rose-300"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>

        {/* Add New Member Form */}
        <form onSubmit={handleAdd} className="mt-6 pt-5 border-t border-white/10 space-y-3.5">
          <div className="text-sm font-bold flex items-center gap-2 text-emerald-300">
            <UserPlus className="w-4 h-4" />
            Add Family Member
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <input
              required
              aria-label="Member display name"
              placeholder="Name (e.g. Nani Ji)"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              className="min-h-[48px] px-3.5 rounded-2xl bg-slate-900 border border-white/10 text-sm"
            />
            <input
              type="number"
              required
              min={1}
              max={110}
              aria-label="Member age"
              value={age}
              onChange={(e) => setAge(Number(e.target.value))}
              placeholder="Age"
              className="min-h-[48px] px-3.5 rounded-2xl bg-slate-900 border border-white/10 text-sm"
            />
            <select
              aria-label="Member persona type"
              value={personaType}
              onChange={(e) => {
                const next = e.target.value as 'KID' | 'ADULT' | 'SENIOR';
                setPersonaType(next);
                setSeniorMode(next === 'SENIOR');
              }}
              className="min-h-[48px] px-3.5 rounded-2xl bg-slate-900 border border-white/10 text-sm"
            >
              <option value="KID">Kid / School</option>
              <option value="ADULT">Adult / Office Commute</option>
              <option value="SENIOR">Senior Citizen</option>
            </select>
          </div>

          <input
            aria-label="Health sensitivity notes"
            placeholder="Health Sensitivity (e.g. Mild Asthma, Pollen Allergy — AES-256 Encrypted)"
            value={healthConditions}
            onChange={(e) => setHealthConditions(e.target.value)}
            className="w-full min-h-[48px] px-3.5 rounded-2xl bg-slate-900 border border-white/10 text-sm"
          />

          <div className="flex flex-wrap items-center gap-4 text-xs text-slate-300">
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={seniorMode}
                onChange={(e) => setSeniorMode(e.target.checked)}
                className="accent-amber-400 w-4 h-4"
              />
              Default to Senior / Easy View (+25% Font)
            </label>
            <label className="flex items-center gap-2">
              Preferred Language:
              <select
                value={lang}
                onChange={(e) => setLang(e.target.value as Language)}
                className="px-2.5 py-1 rounded-xl bg-slate-900 border border-white/10"
              >
                {SUPPORTED_LANGUAGES.map((opt) => (
                  <option key={opt.code} value={opt.code}>
                    {opt.nativeName} ({opt.shortLabel})
                  </option>
                ))}
              </select>
            </label>
          </div>

          {error && <p className="text-xs text-rose-400">{error}</p>}

          <button
            disabled={busy}
            type="submit"
            className="w-full min-h-[48px] rounded-2xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-sm"
          >
            {busy ? 'Saving...' : 'Save Family Member & Switch Layout'}
          </button>
        </form>
      </div>
    </div>
  );
};
