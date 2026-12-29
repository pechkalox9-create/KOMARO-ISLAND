import { cp, mkdir, rm } from 'node:fs/promises';

await rm('www', { recursive: true, force: true });
await mkdir('www', { recursive: true });
await cp('public', 'www', { recursive: true });
console.log('Prepared KOMARO ISLAND web assets for Android.');
