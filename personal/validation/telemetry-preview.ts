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
    .replace('<nav>', '<p>Datos simulados. Esta vista no se conecta a tu PC.</p><nav>')
    .replace(
      'Open-Meteo recibe la ciudad al consultar.',
      'Ejemplo sin conexión. Probá con una ciudad.',
    )
    .replace(
      '</style>',
      `
      #apps, #exit, main, #soundPage > small, #dial, #dial + small { display:none }
      #plot { width:100%;height:145px }
      #plot.large { height:260px }
      #meters span { flex:auto;text-align:center;font-variant-numeric:tabular-nums }
      #state, #automation { display:none }
    </style>`,
    )
    .replace(
      hook,
      `
      let frame=0,simulatedPlaying=true,simulatedIndex=0;
      const artCanvas=document.createElement('canvas');
      artCanvas.width=artCanvas.height=128;
      const brush=artCanvas.getContext('2d');
      brush.fillStyle='#231942';brush.fillRect(0,0,128,128);
      for(let i=0;i<16;i++){
        brush.strokeStyle='hsl('+(165+i*6)+' 80% 73%)';
        brush.beginPath();brush.ellipse(64,64,53,18,i*.2,0,Math.PI*2);brush.stroke();
      }
      const bridge={post(action){
        if(action.startsWith('ytm:'))action=action.slice(4);
        if(action==='info')return widgetResponse({available:true,playing:simulatedPlaying,title:['Órbita','Aurora'][simulatedIndex],
          artist:'GV · Demostración',key:'A'.repeat(64),cover:artCanvas.toDataURL().split(',')[1]});
        if(action==='spectrum')return widgetResponse({bands:Array.from({length:16},(_,i)=>simulatedPlaying?Math.round(50+35*Math.sin(i*.8+Date.now()/300)+10*Math.cos(i)):0)});
        if(action.startsWith('weather:'))return widgetResponse({forecast:{place:action.slice(8)+' (ejemplo)',degrees:21,code:2,wind:8}});
        if(action.includes(':')){
          if(action.startsWith('previous:')||action.startsWith('next:'))simulatedIndex=1-simulatedIndex;
          else simulatedPlaying=action.startsWith('play:');
          return widgetResponse({success:true});
        }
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
