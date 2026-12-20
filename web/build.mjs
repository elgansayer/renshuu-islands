import { courseScript, paperScript } from './curriculum.mjs';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';

const root = path.dirname(fileURLToPath(import.meta.url));
const src = path.join(root, 'src');
let html = fs.readFileSync(path.join(src, 'page.html'), 'utf8');
const css = ['style','builder','journey','academy','kanji'].map(n=>fs.readFileSync(path.join(src,n+'.css'),'utf8')).join('\n');
html = html.replace('@@STYLE@@', () => `<style>\n${css}\n</style>`);
for (const name of ['data', 'book', 'papers', 'builder', 'pack', 'atlas', 'dictionary', 'exam', 'journey', 'art', 'engine', 'background', 'characters', 'kanji', 'walk', 'progress', 'app']) {
  const js = name==='book' ? courseScript() : name==='papers'?paperScript(): fs.readFileSync(path.join(src, name + '.js'), 'utf8');
  new vm.Script(js, { filename: name + '.js' });
  html = html.replace('@@' + name.toUpperCase() + '@@', () => `<script>\n${js}\n</script>`);
}
if (/@@[A-Z]+@@/.test(html)) throw new Error('A build marker was not replaced.');
fs.mkdirSync(path.join(root, 'dist'), { recursive: true });
fs.writeFileSync(path.join(root, 'dist', 'index.html'), html);
console.log(`Built Renshuu Islands (${Buffer.byteLength(html)} bytes).`);
