// @ts-check
import { defineConfig } from 'astro/config';
import mdx from '@astrojs/mdx';

// GitHub Pages 프로젝트 사이트: https://leejk0924.github.io/benchpress/
export default defineConfig({
  site: 'https://leejk0924.github.io',
  base: '/benchpress',
  integrations: [mdx()],
});
