#!/usr/bin/env node
// Adds Native Surface to the app build when capacitor.config sets plugins.VideoPlayer.nativeSurface to true.
require('@capgo/capacitor-native-surface/scripts/capacitor-hook.cjs').runCli({
  pluginRoot: require('node:path').resolve(__dirname, '..'),
  pluginName: 'VideoPlayer',
  configKey: 'VideoPlayer',
});
