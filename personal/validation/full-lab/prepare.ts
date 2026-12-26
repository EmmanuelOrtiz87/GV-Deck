import { copyFileSync, mkdtempSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { tmpdir } from 'node:os';
import { createRequire } from 'node:module';

const target = mkdtempSync(join(tmpdir(), 'gv-full-lab-'));
const rc2 = process.argv[2] === '--rc2';
if (rc2)
  copyFileSync(join(import.meta.dirname, 'WindowsPlayer.cs'), join(target, 'WindowsPlayer.cs'));
const controllers = resolve(import.meta.dirname, '../../../host/src/MacroDeckHost/Api/Controllers');
for (const file of ['GvPanels.cs', 'GvTelemetry.cs', 'GvHardware.cs'])
  copyFileSync(join(controllers, file), join(target, file));
copyFileSync(join(import.meta.dirname, 'Program.cs'), join(target, 'Program.cs'));
copyFileSync(join(import.meta.dirname, 'Replica.cs'), join(target, 'Replica.cs'));
copyFileSync(join(import.meta.dirname, 'CandidatePlayer.cs'), join(target, 'CandidatePlayer.cs'));
if (process.argv[2] === '--rc') {
  const sharp = createRequire(import.meta.url)('sharp');
  await sharp(resolve(import.meta.dirname, '../../android/gv.png'))
    .resize(128, 128)
    .png({ palette: true })
    .toFile(join(target, 'cover.png'));
}
writeFileSync(
  join(target, 'Full.csproj'),
  `<Project Sdk="Microsoft.NET.Sdk.Web">
<PropertyGroup><TargetFramework>${rc2 ? 'net10.0-windows10.0.19041.0' : 'net10.0'}</TargetFramework><Nullable>enable</Nullable><ImplicitUsings>enable</ImplicitUsings><EnableDefaultCompileItems>false</EnableDefaultCompileItems><EnableDefaultContentItems>false</EnableDefaultContentItems></PropertyGroup>
<ItemGroup><PackageReference Include="NAudio.Wasapi" Version="2.2.1"/><Compile Include="*.cs"/></ItemGroup>
</Project>`,
);
writeFileSync(join(target, 'lab-only.flag'), 'full-lab');
console.log(target);
