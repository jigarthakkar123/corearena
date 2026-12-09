import React, { createContext, useContext, useEffect, useState } from 'react';

export type ThemeId = 'swiss' | 'industrial' | 'retro';

interface ThemeContextValue {
  theme: ThemeId;
  setTheme: (theme: ThemeId) => void;
  monacoTheme: 'vs' | 'vs-dark';
}

const ThemeContext = createContext<ThemeContextValue | null>(null);

export function ThemeProvider({ children }: { children: React.ReactNode }) {
  const [theme, setThemeState] = useState<ThemeId>(() => {
    const saved = localStorage.getItem('codearena_theme');
    if (saved === 'swiss' || saved === 'industrial' || saved === 'retro') {
      return saved;
    }
    return 'swiss';
  });

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    localStorage.setItem('codearena_theme', theme);
  }, [theme]);

  const setTheme = (t: ThemeId) => setThemeState(t);
  const monacoTheme = theme === 'swiss' ? 'vs' : 'vs-dark';

  return (
    <ThemeContext.Provider value={{ theme, setTheme, monacoTheme }}>
      {children}
    </ThemeContext.Provider>
  );
}

export function useTheme() {
  const ctx = useContext(ThemeContext);
  if (!ctx) throw new Error('useTheme must be used inside ThemeProvider');
  return ctx;
}
