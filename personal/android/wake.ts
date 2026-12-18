import { networkInterfaces } from 'node:os';

// Only the adapter serving the configured PC. Never fall back to the first NIC.
export function wakeMac(pc: string): string {
  if (!pc) return '';
  const matches = Object.values(networkInterfaces()).flat().filter(
    nic => nic && !nic.internal && nic.family === 'IPv4' && nic.address === pc
  );
  const mac = matches.length === 1 ? matches[0]?.mac.toLowerCase() : '';
  return mac && /^[\da-f][02468ace](:[\da-f]{2}){5}$/.test(mac) && mac !== '00:00:00:00:00:00' ? mac : '';
}
