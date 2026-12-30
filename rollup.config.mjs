export default {
  input: 'dist/esm/index.js',
  output: [
    {
      file: 'dist/plugin.js',
      format: 'iife',
      name: 'capacitorVideoPlayer',
      globals: {
        '@capacitor/core': 'capacitorExports',
        '@capgo/capacitor-native-surface': 'capacitorNativeSurface',
        'hls.js': 'Hls',
      },
      sourcemap: true,
      inlineDynamicImports: true,
    },
    {
      file: 'dist/plugin.cjs.js',
      format: 'cjs',
      sourcemap: true,
      inlineDynamicImports: true,
    },
  ],
  external: ['@capacitor/core', '@capgo/capacitor-native-surface', 'hls.js'],
};
