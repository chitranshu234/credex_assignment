import { useId } from "react";

export function BrandMark({ size = 30 }: { size?: number }) {
  const beads = [0, 1, 2, 3, 4, 5].map((i) => {
    const a = (i / 6) * Math.PI * 2 - Math.PI / 2 + 0.35;
    return {
      x: 16 + Math.cos(a) * 11,
      y: 16 + Math.sin(a) * 11,
      r: i === 0 ? 3.2 : i % 2 ? 2.2 : 2.7
    };
  });

  return (
    <svg width={size} height={size} viewBox="0 0 32 32" aria-hidden="true">
      {beads.map((b, i) => (
        <circle key={i} cx={b.x} cy={b.y} r={b.r} fill="#113b2c" opacity={i === 0 ? 1 : 0.82} />
      ))}
      <path
        d="M11 16a5 5 0 0 1 10 0M21 16a5 5 0 0 1-10 0"
        fill="none"
        stroke="#15803d"
        strokeWidth="2.4"
        strokeLinecap="round"
        strokeDasharray="12 3.6"
      />
    </svg>
  );
}

export function SkyBackdrop() {
  const uid = useId().replace(/[^a-zA-Z0-9]/g, "");
  const rings = [
    { r: 760, cls: "tt-ring", dur: 90, sats: [0.09, 0.62] },
    { r: 590, cls: "tt-ring-soft", dur: 70, sats: [0.35] },
    { r: 910, cls: "tt-ring-soft", dur: 115, sats: [0.78] }
  ];

  return (
    <div className="tt-sky" aria-hidden="true">
      <svg className="tt-orbits" viewBox="0 0 1800 1800">
        <defs>
          {rings.map((g, i) => (
            <path
              key={i}
              id={`${uid}-o-${i}`}
              d={`M900 ${1040 - g.r}a${g.r} ${g.r} 0 1 1 0 ${2 * g.r}a${g.r} ${g.r} 0 1 1 0 ${-2 * g.r}`}
            />
          ))}
        </defs>
        {rings.map((g, i) => (
          <circle key={i} className={g.cls} cx="900" cy="1040" r={g.r} />
        ))}
        {rings.map((g, i) =>
          g.sats.map((s, j) => (
            <circle key={`${i}-${j}`} className="tt-sat" r={i === 0 ? 3 : 2.2}>
              <animateMotion dur={`${g.dur}s`} repeatCount="indefinite" begin={`${-s * g.dur}s`}>
                <mpath href={`#${uid}-o-${i}`} />
              </animateMotion>
            </circle>
          ))
        )}
      </svg>
    </div>
  );
}
