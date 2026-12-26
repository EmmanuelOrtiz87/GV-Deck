import { copyFileSync, mkdtempSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { tmpdir } from 'node:os';

const target = mkdtempSync(join(tmpdir(), 'gv-full-lab-'));
const controllers = resolve(import.meta.dirname, '../../../host/src/MacroDeckHost/Api/Controllers');
for (const file of ['GvPanels.cs', 'GvTelemetry.cs', 'GvHardware.cs'])
  copyFileSync(join(controllers, file), join(target, file));
copyFileSync(join(import.meta.dirname, 'Program.cs'), join(target, 'Program.cs'));
copyFileSync(join(import.meta.dirname, 'Replica.cs'), join(target, 'Replica.cs'));
writeFileSync(
  join(target, 'Full.csproj'),
  `<Project Sdk="Microsoft.NET.Sdk.Web">
<PropertyGroup><TargetFramework>net10.0</TargetFramework><Nullable>enable</Nullable><ImplicitUsings>enable</ImplicitUsings><EnableDefaultCompileItems>false</EnableDefaultCompileItems><EnableDefaultContentItems>false</EnableDefaultContentItems></PropertyGroup>
<ItemGroup><PackageReference Include="NAudio.Wasapi" Version="2.2.1"/><Compile Include="*.cs"/></ItemGroup>
</Project>`,
);
writeFileSync(join(target, 'lab-only.flag'), 'full-lab');
console.log(target);
