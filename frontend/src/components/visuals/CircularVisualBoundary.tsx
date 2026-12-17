import React from 'react';
import { Recycle } from 'lucide-react';

interface State {
  hasError: boolean;
}

export class CircularVisualBoundary extends React.Component<{ children: React.ReactNode }, State> {
  state: State = { hasError: false };

  static getDerivedStateFromError(): State {
    return { hasError: true };
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="glass-panel flex h-64 w-64 mx-auto flex-col items-center justify-center rounded-full p-6 text-center">
          <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-forest-700 text-white">
            <Recycle className="h-8 w-8" />
          </div>
          <p className="mt-3 text-sm font-bold text-forest-900">Closed-Loop Recovery</p>
        </div>
      );
    }
    return this.props.children;
  }
}
