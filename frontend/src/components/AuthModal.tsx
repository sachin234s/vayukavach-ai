import React, { useState } from 'react';
import { KeyRound, X } from 'lucide-react';
import { api, setAuthToken } from '../api';
import { useEscapeKey } from '../hooks/useEscapeKey';

interface Props {
  open: boolean;
  onClose: () => void;
  onAuthenticated: () => void;
}

export const AuthModal: React.FC<Props> = ({ open, onClose, onAuthenticated }) => {
  useEscapeKey(open, onClose);
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('sharma.demo@vayukavach.in');
  const [password, setPassword] = useState('SharmaDemo@2026');
  const [displayName, setDisplayName] = useState('');
  const [familyName, setFamilyName] = useState('');
  const [cityKey, setCityKey] = useState('DELHI');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  if (!open) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const res =
        mode === 'login'
          ? await api.login(email, password)
          : await api.register({ email, password, displayName, familyName, cityKey });
      setAuthToken(res.token);
      onAuthenticated();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="auth-modal-title"
      className="fixed inset-0 z-[1000] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
    >
      <div className="glass-card w-full max-w-md rounded-3xl p-6 text-slate-100">
        <div className="flex items-center justify-between pb-4 border-b border-white/10">
          <div className="flex items-center gap-2.5">
            <KeyRound className="w-5 h-5 text-sky-400" />
            <h2 id="auth-modal-title" className="text-lg font-bold">
              {mode === 'login' ? 'Sign In to Household' : 'Create Family Shield'}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close auth modal"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-white/5 hover:bg-white/10"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5 mt-4">
          {mode === 'register' && (
            <>
              <input
                required
                aria-label="Your name"
                placeholder="Your Name (e.g. Ananya Verma)"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                className="w-full min-h-[48px] px-4 rounded-2xl bg-slate-900 border border-white/10 text-sm"
              />
              <input
                required
                aria-label="Family name"
                placeholder="Family Name (e.g. Verma Household)"
                value={familyName}
                onChange={(e) => setFamilyName(e.target.value)}
                className="w-full min-h-[48px] px-4 rounded-2xl bg-slate-900 border border-white/10 text-sm"
              />
              <select
                aria-label="Home city"
                value={cityKey}
                onChange={(e) => setCityKey(e.target.value)}
                className="w-full min-h-[48px] px-4 rounded-2xl bg-slate-900 border border-white/10 text-sm"
              >
                <option value="DELHI">Delhi (Anand Vihar)</option>
                <option value="BENGALURU">Bengaluru (Silk Board)</option>
                <option value="MUMBAI">Mumbai (BKC)</option>
                <option value="KOLKATA">Kolkata (Ballygunge)</option>
                <option value="PUNE">Pune (Shivajinagar)</option>
              </select>
            </>
          )}

          <input
            type="email"
            required
            aria-label="Email address"
            placeholder="Email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="w-full min-h-[48px] px-4 rounded-2xl bg-slate-900 border border-white/10 text-sm"
          />
          <input
            type="password"
            required
            minLength={6}
            aria-label="Password"
            placeholder="Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className="w-full min-h-[48px] px-4 rounded-2xl bg-slate-900 border border-white/10 text-sm"
          />

          {error && <p className="text-xs text-rose-400">{error}</p>}

          <button
            disabled={loading}
            type="submit"
            className="w-full min-h-[48px] rounded-2xl bg-sky-500 hover:bg-sky-400 text-slate-950 font-bold text-sm"
          >
            {loading ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account'}
          </button>
        </form>

        <div className="mt-4 pt-4 border-t border-white/10 flex items-center justify-between text-xs text-slate-400">
          <button
            type="button"
            onClick={() => {
              setMode(mode === 'login' ? 'register' : 'login');
              setError(null);
            }}
            className="text-sky-400 hover:underline font-medium"
          >
            {mode === 'login' ? 'New family? Register here' : 'Already registered? Sign in'}
          </button>
          <span>Demo user prefilled</span>
        </div>
      </div>
    </div>
  );
};
