import { readFileSync, writeFileSync } from 'node:fs';

// Reuse Studio's validator, rendering, history and file format. No server or native API.
export function portableStudio() {
  const html = readFileSync(new URL('../design/studio.html', import.meta.url), 'utf8');
  const start = "send('ready');";
  if (!html.includes(start)) throw Error('Studio startup changed');
  return html
    .replace(
      '<script>',
      '<script>window.GVStudio={post:function(value){portable(JSON.parse(value))}}</script><script>',
    )
    .replace(
      start,
      String.raw`
 function portable(message){
   if(message.op==='import')return pickLocal(false);
   if(message.op!=='apply' && message.op!=='export')return;
   const json=JSON.stringify(validate(message.data));
   const blob=new Blob([json],{type:'application/octet-stream'});
   if(blob.size>8000000)return notify('El diseño supera los 8 MB.');
   const link=document.createElement('a');
   link.href=URL.createObjectURL(blob);
   link.download='Panel.gvstyle';
   document.body.append(link);link.click();link.remove();
   setTimeout(()=>URL.revokeObjectURL(link.href),30000);
   notify('Verificá la descarga antes de cerrar el Estudio.');
 }
 function pickLocal(profile){
   const picker=document.createElement('input');
   picker.type='file';
   picker.onchange=async()=>{
     const file=picker.files[0];
     if(!file)return;
     try{
       if(file.size>(profile?16777216:8000000))throw Error();
       const input=JSON.parse(await file.text());
       if(!profile){
         receive({imported:input});
         return;
       }
       const layout=[];
       if(!Array.isArray(input.folders)||input.folders.length>128)throw Error();
       const seen=new Set();
       for(const f of input.folders){
         const rows=f.rows??input.defaultRows??3,cols=f.cols??input.defaultColumns??5;
         if(![rows,cols].every(n=>Number.isInteger(n)&&n>=1&&n<=32)||rows*cols>256||!Array.isArray(f.widgets))throw Error();
         const cells=new Set();
         for(const w of f.widgets){
           const x=w.positionX,y=w.positionY,key='b/'+f.id+'/'+w.id;
           if(!/^b\/[a-f0-9-]{36}\/[a-f0-9-]{36}$/i.test(key)||seen.has(key)||cells.has(y*cols+x)
               ||!Number.isInteger(x)||!Number.isInteger(y)||x<0||x>=cols||y<0||y>=rows||layout.length>=2048)throw Error();
           seen.add(key); cells.add(y*cols+x);
           let label='';
           try{label=JSON.parse(w.data).label}catch{ /* optional display text */ }
           layout.push({key,x,y,cols,rows,group:String(f.name||'Panel').slice(0,64),name:String(label||y*cols+x+1).slice(0,48)});
         }
       }
       if(!layout.length)throw Error();
       initPortable(layout,model);
     }catch{notify('Revisá el tipo, las dimensiones y el tamaño del archivo.');}
   };
   picker.click();
 }
 function initPortable(layout,styles){
   receive({packet:{layout,styles}});
   for(const id of ['sync','pull','push']) $(id).hidden=true;
   $('classic').textContent='Abrir perfil';
   $('classic').onclick=()=>pickLocal(true);
   $('apply').textContent='Descargar diseño';
   $('hint').textContent='Vista local · Abrí un perfil JSON para personalizar sus teclas. Las acciones quedan fuera del diseño.';
   notify('Solo archivos locales. Sin conexión a la PC.');
 }
 initPortable(Array.from({length:15},(_,i)=>({key:'b/'+'0'.repeat(36)+'/'+String(i+1).padStart(36,'0'),
   name:String(i+1),group:'Ejemplo · 3 × 5',rows:3,cols:5,x:i%5,y:Math.floor(i/5)})),{v:1});
 `,
    );
}
if (process.argv[1]?.endsWith('web.ts') && process.argv[2])
  writeFileSync(process.argv[2], portableStudio(), { flag: 'wx' });
