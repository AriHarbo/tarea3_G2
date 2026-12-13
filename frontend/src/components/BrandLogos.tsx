import React from 'react';

interface LogoProps {
  compact?: boolean;
  className?: string;
}

/** Reference vector emblem for Grupo Santorun used on login and footers. */
export const GrupoSantorunLogo: React.FC<LogoProps> = ({ compact = false, className = '' }) => (
  <div className={`santorun-brand ${compact ? 'is-compact' : ''} ${className}`.trim()}>
    <svg
      className="santorun-mark"
      viewBox="0 0 40 40"
      width={compact ? 24 : 30}
      height={compact ? 24 : 30}
      aria-hidden="true"
    >
      <polygon
        points="20,2 25,13 38,14 28,22 31,35 20,28 9,35 12,22 2,14 15,13"
        fill="#0E3540"
      />
      <circle cx="20" cy="20" r="9.5" fill="#C9982F" />
      <text
        x="20"
        y="24"
        textAnchor="middle"
        fill="#FFFFFF"
        fontSize="13"
        fontWeight="800"
        fontFamily="Archivo, sans-serif"
      >
        S
      </text>
    </svg>
    <div className="santorun-text">
      <span className="santorun-prefix f-body">Grupo</span>
      <span className="santorun-name f-disp">Santorun</span>
    </div>
  </div>
);

/** Geometric triangular emblem for the tenant header on login and company selection screens. */
export const TenantEmblem: React.FC<{ size?: number }> = ({ size = 32 }) => (
  <svg viewBox="0 0 36 32" width={size} height={Math.round(size * 0.89)} aria-hidden="true">
    <polygon points="18,2 34,30 2,30" fill="#0E3540" />
    <polygon points="18,12 25,25 11,25" fill="#C9982F" />
  </svg>
);

const COMPANY_COLORS = [
  'var(--co-ferricosta)',
  'var(--co-asescont)',
  'var(--co-plastimar)',
  'var(--brand)',
];

/** Displays the company's configured logo or a clean typographic emblem colored from the reference palette. */
export const CompanyAvatar: React.FC<{
  code: string;
  tradeName: string;
  logoUrl: string | null;
  index: number;
}> = ({ code, tradeName, logoUrl, index }) => {
  const [imgFailed, setImgFailed] = React.useState(false);

  if (logoUrl && !imgFailed) {
    return (
      <div className="company-avatar company-avatar-img">
        <img src={logoUrl} alt={tradeName} onError={() => setImgFailed(true)} />
      </div>
    );
  }

  const initials = (code || tradeName).trim().slice(0, 2).toUpperCase();
  const bgColor = COMPANY_COLORS[index % COMPANY_COLORS.length];

  return (
    <div className="company-avatar f-disp" style={{ backgroundColor: bgColor }} aria-hidden="true">
      {initials}
    </div>
  );
};
