import { readFileSync, writeFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';

/** Render the real graph in isolation. No profile, network or device bridge is required. */
export function telemetryPreview() {
  const source = readFileSync(new URL('../design/mixer.html', import.meta.url), 'utf8');
  const hook = 'const bridge = window.GVMix;';
  if (!source.includes(hook)) throw Error('Mixer bridge changed');
  return source
    .replace("connect-src 'self'", "connect-src 'none'")
    .replace('GV Deck · Mezclador', 'GV Deck 2.7 · Simulación')
    .replace('GV Deck · En vivo', 'GV Deck 2.7 · Simulación')
    .replace('<details>', '<details open>')
    .replace('Historial y dial', 'Historial de ejemplo')
    .replace('<nav>', '<p>Datos simulados. Esta vista no se conecta a tu PC.</p><nav hidden>')
    .replace(
      '</style>',
      `
      #apps, #exit, main, #soundPage > small, #dial, #dial + small { display:none }
      #plot { width:100%;height:145px }
      #plot.large { height:260px }
      #meters span { flex:auto;text-align:center;font-variant-numeric:tabular-nums }
      #state { display:none }
    </style>`,
    )
    .replace(
      hook,
      `
      let frame=0;
      const bridge={post(action){
        if(action!=='mixer')return;
        const n=frame++===0?30:1;
        for(let i=0;i<n;i++){
          const x=frame+i;
          receive({sessions:[],live:{
            cpu:Math.round(28+12*Math.sin(x)+x%4*5),
            ram:Math.round(53+3*Math.cos(x/4)),disk:68,
            rxMbps:Math.round(80+40*Math.cos(x)+x%3*10)/10,
            gpu:Math.round(48+22*Math.cos(x)),gpuC:Math.round(55+6*Math.sin(x)),otherDisk:72,
            txMbps:Math.round(21+12*Math.sin(x))/10
          }});
        }
        if(n===30)frame=30;
      }};
    `,
    );
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href && process.argv[2])
  writeFileSync(process.argv[2], telemetryPreview(), { flag: 'wx' });
