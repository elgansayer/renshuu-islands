import fs from 'node:fs';
import vm from 'node:vm';
import {courseScript,paperScript} from './web/curriculum.mjs';
import {fileURLToPath} from 'node:url';
import assert from 'node:assert/strict';
process.chdir(fileURLToPath(new URL('.',import.meta.url)));
const c=vm.createContext({});c.window=c;
const read=name=>fs.readFileSync('web/src/'+name+'.js','utf8');
const run=src=>vm.runInContext(src,c);
fs.mkdirSync('data',{recursive:true});
const save=(name,x)=>fs.writeFileSync('data/'+name+'.json',JSON.stringify(x)+'\n');
run(read('data'));save('legacy',c.RI_DATA);
run(courseScript()); run(paperScript());run(read('characters'));run(read('walk'));
const book=c.RI_BOOK;
assert.equal(book.units.length,620);assert.equal(new Set(book.sentences.map(s=>s.id)).size,9300);
assert.equal(book.sentences.length,9300);
for(const key of ['BOOK','PAPERS','WORDS','CHARACTERS','EXTRA_WORDS']) {
 const v=c['RI_'+key];save(key.toLowerCase(),v);console.log(key,Object.keys(v).length,Object.keys(v).slice(0,6));
}
const papers=Object.values(c.RI_PAPERS).flat();
const summary={islands:book.units.length,lines:book.sentences.length,...Object.fromEntries(['questions','context','later'].map(k=>[k,book.units.reduce((n,u)=>n+(u[k]?.length??0),0)])),papers:papers.length,items:papers.flat().length,words:c.RI_WORDS.length,characters:Object.keys(c.RI_CHARACTERS).length};
save('counts',summary);console.log(summary);
const cases=[];
for(const [mode,opts] of [['listen',{}],['listen',{order:'guided'}],['listen',{order:'ja-en'}],['listen',{englishOnly:true}],['listen',{bilingual:false}],['repeat',{meaning:true}],['shadow',{gap:0}],['shadow',{gap:2000}],['recall',{}]]){
 const line=book.sentences[0],walk={...c.RIWalk.clean(null,new Set()),mode,...opts};
 const settings={shadowReps:3,shadowGap:2500,handsFreeGap:3000,handsFreeJpReps:1};
 cases.push({lineId:line.id,walk,settings,clips:c.RIWalk.clips({walk,settings},line)});
}
save('player-cases',cases);
