import { Capacitor } from '@capacitor/core';
import { afterEach, expect, mock, spyOn, test } from 'bun:test';

import { VideoPlayerSurface } from '../src/surface';

const starts: Record<string, string>[] = [];
const loads: Record<string, string>[] = [];

class Backend {
  constructor(_element: HTMLElement, config: { options: Record<string, string> }) {
    starts.push(config.options);
  }

  async start() {}
  async stop() {}
  async mount() {}
  async unmount() {}

  async sendCommand(command: string, payload: Record<string, string>) {
    if (command === 'load') loads.push(payload);
  }
}

mock.module('@capgo/capacitor-native-surface', () => ({ NativeSurfaceClient: Backend, NativeViewController: Backend }));

afterEach(() => {
  mock.restore();
  starts.length = 0;
  loads.length = 0;
});

function createSurface(mode: 'canvas' | 'same-layer') {
  spyOn(Capacitor, 'isNativePlatform').mockReturnValue(true);
  return new VideoPlayerSurface({ tagName: 'CANVAS' } as HTMLElement, {
    mode,
    url: 'https://media.example/video',
    headers: { Authorization: 'original' },
  });
}

test('startup reads settings after the runtime import', async () => {
  const surface = createSurface('canvas');
  const starting = surface.start();
  await Promise.resolve();
  await Promise.all([surface.setMuted(true), surface.setVolume(0.5), surface.setRate(2), starting]);
  expect(starts[0]).toMatchObject({ muted: 'true', volume: '0.5', rate: '2' });
});

test('canvas explicitly clears credentials on an origin change and keeps them cleared after restart', async () => {
  const surface = createSurface('canvas');
  await surface.start();
  await surface.load('https://media.example/second');
  expect(loads[0].headers).toBeUndefined();
  await surface.load('https://cdn.example/video');
  expect(loads[1].headers).toBe('{}');
  await surface.stop();
  await surface.start();
  expect(starts[1].headers).toBe('{}');
});

test('same-layer retains headers only for the same HTTP origin and honors replacements', async () => {
  const surface = createSurface('same-layer');
  await surface.start();
  await surface.load('https://MEDIA.example:443/second');
  expect(starts[1].headers).toBe(starts[0].headers);
  await surface.load('https://media.example:8443/video');
  expect(starts[2].headers).toBe('{}');
  await surface.load('https://cdn.example/video', { headers: { Authorization: 'replacement' } });
  expect(starts[3].headers).toBe('{"Authorization":"replacement"}');
  await surface.load('file:///video');
  expect(starts[4].headers).toBe('{}');
});

test('canvas clears headers when load switches from HTTPS to HTTP on the same host', async () => {
  const surface = createSurface('canvas');
  await surface.start();
  await surface.load('http://media.example/video');
  expect(loads[0].headers).toBe('{}');
});
