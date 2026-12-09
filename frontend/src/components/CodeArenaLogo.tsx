interface CodeArenaLogoProps {
  size?: 'sm' | 'md' | 'lg';
  showWordmark?: boolean;
}

export function CodeArenaLogo({ size = 'md', showWordmark = true }: CodeArenaLogoProps) {
  const dims = size === 'sm' ? 26 : size === 'lg' ? 40 : 30;

  return (
    <span className="inline-flex items-center gap-2.5 select-none">
      <svg
        width={dims}
        height={dims}
        viewBox="0 0 36 36"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        className="shrink-0"
        aria-hidden="true"
      >
        {/* Outer architectural C-frame */}
        <path
          d="M21 5H10C7.23858 5 5 7.23858 5 10V26C5 28.7614 7.23858 31 10 31H21"
          stroke="var(--text)"
          strokeWidth="3.2"
          strokeLinecap="square"
        />
        {/* Kinetic arena chevron / A-blade */}
        <path
          d="M15 26L23.5 9L32 26H27.2L23.5 18.2L19.8 26H15Z"
          fill="var(--accent)"
        />
        {/* Crossbar accent */}
        <rect x="20.5" y="21.5" width="6" height="2.6" fill="var(--bg)" />
      </svg>

      {showWordmark && (
        <span
          className="font-extrabold tracking-tight text-[var(--text)] leading-none"
          style={{
            fontFamily: 'var(--font-display)',
            fontSize: size === 'lg' ? '1.35rem' : '1.08rem',
          }}
        >
          Code<span className="text-[var(--accent)]">Arena</span>
        </span>
      )}
    </span>
  );
}
