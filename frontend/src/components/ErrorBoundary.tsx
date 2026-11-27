import React from 'react';
import { AlertTriangle } from 'lucide-react';

interface State {
  hasError: boolean;
  message: string;
}

/**
 * Top-level error boundary preventing uncaught React render failures from blanking the screen.
 */
export class ErrorBoundary extends React.Component<{ children: React.ReactNode }, State> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, message: error.message || 'Unexpected rendering error' };
  }

  override render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen flex items-center justify-center bg-[#0B0F17] text-slate-100 p-6">
          <div className="glass-card max-w-md rounded-3xl p-6 text-center space-y-3 border border-rose-400/30">
            <AlertTriangle className="w-10 h-10 text-amber-300 mx-auto" />
            <h1 className="text-lg font-bold">VayuKavach Shield Recovery</h1>
            <p className="text-xs text-slate-300">{this.state.message}</p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="min-h-[44px] px-4 rounded-2xl bg-sky-500 text-slate-950 font-bold text-xs"
            >
              Reload Portal
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
