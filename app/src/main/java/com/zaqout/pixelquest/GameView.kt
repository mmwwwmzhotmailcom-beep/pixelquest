package com.zaqout.pixelquest
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>بيكس كويست - اللعبة الكاملة</title>
<style>
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
body{margin:0;background:#111;overflow:hidden;font-family:Tahoma,sans-serif;user-select:none}
canvas{background:#5EB6FF;width:100%;max-width:1000px;height:auto;aspect-ratio:16/9;border:4px solid #000;image-rendering:pixelated}
#wrap{width:100vw;height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;background:#111}
#hud{width:100%;max-width:1000px;display:flex;justify-content:space-between;background:#000;color:#fff;padding:8px 12px;font-weight:900;font-size:15px}
#hud span{color:#FFD93D}
#controls{width:100%;max-width:1000px;display:flex;justify-content:space-between;padding:12px 10px}
#controls div{display:flex;gap:10px}
.btn{width:68px;height:68px;border-radius:50%;border:3px solid #fff;background:#222;color:#fff;font-size:28px}
.btn:active{background:#E74C3C}
.btn.jump{width:82px;height:82px;background:#E74C3C}
#startScreen{position:fixed;inset:0;background:linear-gradient(#5EB6FF,#2ECC71);display:flex;flex-direction:column;align-items:center;justify-content:center;color:#fff;z-index:100;text-align:center;padding:20px}
#startScreen h1{font-size:44px;margin:5px;color:#FFD93D;text-shadow:4px 4px 0 #E74C3C,-2px -2px 0 #000}
#startScreen p{font-size:17px;line-height:1.9;color:#000;font-weight:700;background:#fff;padding:12px 18px;border-radius:15px}
#startBtn{padding:16px 45px;font-size:24px;background:#E74C3C;color:#fff;border:4px solid #fff;border-radius:15px;font-weight:900;margin-top:10px}
#musicBtn{position:fixed;top:10px;left:10px;z-index:200;background:#fff;border:none;padding:10px 14px;border-radius:50%;font-size:22px}
</style>
</head>
<body>
<button id="musicBtn" onclick="toggleMusic()">🔊</button>
<div id="startScreen">
<h1>⭐ بيكس كويست ⭐</h1>
<p>البطل: الشاب بالهودي الأزرق<br>🎵 موسيقى + مؤثرات صوتية<br>🏰 مرحلتين: العالم + قلعة باوزر<br>⭐ خذ النجمة واقتل الكل<br>🏆 اقتل باوزر لتفوز باللعبة</p>
<button id="startBtn" onclick="startGame()">ابدأ اللعب ▶</button>
<p style="font-size:13px;background:none;color:#fff">كمبيوتر: أسهم + مسافة | جوال: أزرار تحت</p>
</div>
<div id="wrap">
<div id="hud"><div>🪙 <span id="coins">0</span> | ⭐ <span id="score">0</span> | 🏆 أعلى: <span id="best">0</span></div><div>❤️ <span id="lives">3</span> | ⏱️ <span id="time">300</span> | <span id="levelName">عالم 1-1</span></div></div>
<canvas id="game" width="960" height="540"></canvas>
<div id="controls"><div><button class="btn" ontouchstart="keys.left=true" ontouchend="keys.left=false" onmousedown="keys.left=true" onmouseup="keys.left=false">◀</button><button class="btn" ontouchstart="keys.right=true" ontouchend="keys.right=false" onmousedown="keys.right=true" onmouseup="keys.right=false">▶</button></div><div><button class="btn" onclick="hitEnemy()">👊</button><button class="btn jump" onclick="doJump()">⬆</button></div></div>
</div>
<script>
const canvas=document.getElementById('game'); const ctx=canvas.getContext('2d');
const TILE=48; let keys={left:false,right:false};
let started=false, gameOver=false, won=false, musicOn=true, starMode=false, starTimer=0;
let score=0, coinsCollected=0, lives=3, timeLeft=300, camX=0, level=1;
let best=localStorage.getItem('pixelBest')||0; document.getElementById('best').innerText=best;

// ===== الموسيقى والمؤثرات =====
let audioCtx=null, musicTimer=null;
function getAudio(){ if(!audioCtx) audioCtx=new (window.AudioContext||window.webkitAudioContext)(); if(audioCtx.state=='suspended') audioCtx.resume(); return audioCtx; }
function playNote(freq,dur,type='square',vol=0.12,when=0){
  if(!musicOn) return; try{ let a=getAudio(); let o=a.createOscillator(); let g=a.createGain(); o.type=type; o.frequency.value=freq; g.gain.setValueAtTime(vol,a.currentTime+when); g.gain.exponentialRampToValueAtTime(0.001,a.currentTime+when+dur); o.connect(g); g.connect(a.destination); o.start(a.currentTime+when); o.stop(a.currentTime+when+dur);}catch(e){}
}
function playCoin(){ playNote(988,0.08); playNote(1319,0.25,'square',0.12,0.08); }
function playJump(){ playNote(400,0.15,'square',0.1); playNote(800,0.2,'square',0.1,0.05); }
function playBreak(){ playNote(150,0.2,'sawtooth',0.15); }
function playHit(){ playNote(200,0.1,'sawtooth',0.2); playNote(100,0.15,'sawtooth',0.2,0.05); }
function playDie(){ [600,500,400,300,200,100].forEach((f,i)=>playNote(f,0.15,'square',0.12,i*0.12)); }
function playWin(){ [523,659,784,1046,784,1046].forEach((f,i)=>playNote(f,0.3,'square',0.15,i*0.15)); }
function playStar(){ [1000,1200,1400,1600].forEach((f,i)=>playNote(f,0.12,'triangle',0.15,i*0.08)); }
// لحن ماريو الشهير
const marioMelody=[659,659,0,659,0,523,659,0,784,0,392,0,523,0,392,0,440,0,494,0,466,440,0,494,784,0,880,0,698,784,0,659,0,523,659,0,784];
const marioDur=[0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12,0.12];
function startMusic(){
  if(musicTimer) return; let idx=0;
  musicTimer=setInterval(()=>{
    if(!musicOn||!started) return;
    let f=marioMelody[idx % marioMelody.length]; if(f>0) playNote(f,marioDur[idx % marioDur.length],'square',0.07);
    idx++;
  },135);
}
function toggleMusic(){ musicOn=!musicOn; document.getElementById('musicBtn').innerText=musicOn?'🔊':'🔇'; }

// ===== المستويات =====
const LEVEL1=[
"                                                                                                    ",
"                                                                                                    ",
"                      S                                                                            ",
"                                                                                                    ",
"                      ?                    ? ? ?              C C C                               ",
"               ?         C C C           ? ? ? ?            ########                             ",
"        C     ###        #####                    C C                               F              ",
"       ###                         E      E                    E          E                     ",
"  P             ? ? ? ?      E        #########          #########        #########     #########",
"XXXXXXXXXXXXXXXXXXXX  XXXX  XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
"XXXXXXXXXXXXXXXXXXXX  XXXX  XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
];
const LEVEL2=[
"                                                                                                    ",
"                                                                                                    ",
"                      S                    C C C                                                   ",
"                                                                                                    ",
"               ? ? ? ?              ? ? ? ?          B                                           ",
"        C     #########           #########         ###                         F               ",
"       ###                         E      E                    E          E                     ",
"  P             ? ? ? ?      E        #########          #########        #########     #########",
"XXXXXXXXXXXXXXXXXXXX  XXXX  XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
"XXXXXXXXXXXXXXXXXXXX  XXXX  XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
];
let LEVEL=LEVEL1, ROWS=LEVEL.length, COLS=LEVEL[0].length;
let blocks=[], enemies=[], coinsArr=[], questionBlocks=[], stars=[], flagX=0, bowser=null;
let player={x:60,y:300,w:38,h:54,vy:0,onGround:false,dir:1,frame:0,frameTimer:0,state:2};
const img=new Image(); img.src='player.png'; let imgLoaded=false; img.onload=()=>imgLoaded=true;

function buildLevel(){
  LEVEL = level==1 ? LEVEL1 : LEVEL2;
  ROWS=LEVEL.length; COLS=LEVEL[0].length;
  blocks=[]; enemies=[]; coinsArr=[]; questionBlocks=[]; stars=[]; bowser=null;
  for(let y=0;y<ROWS;y++) for(let x=0;x<COLS;x++){
    let ch=LEVEL[y][x]; let px=x*TILE, py=y*TILE;
    if(ch=='X') blocks.push({x:px,y:py,w:TILE,h:TILE,type:'ground'});
    if(ch=='#') blocks.push({x:px,y:py,w:TILE,h:TILE,type:'brick'});
    if(ch=='?') questionBlocks.push({x:px,y:py,w:TILE,h:TILE,hit:false});
    if(ch=='C') coinsArr.push({x:px+10,y:py+5,w:28,h:28,taken:false});
    if(ch=='S') stars.push({x:px,y:py,w:36,h:36,taken:false});
    if(ch=='E') enemies.push({x:px,y:py+8,w:36,h:40,dir:-1,alive:true});
    if(ch=='B') bowser={x:px,y:py-40,w:90,h:110,hp:5,alive:true,dir:-1};
    if(ch=='P'){player.x=px;player.y=py;}
    if(ch=='F') flagX=px;
  }
  camX=0; document.getElementById('levelName').innerText = level==1?'عالم 1-1':'قلعة باوزر 🏰';
  if(level==2) document.body.style.background='#330000';
}
buildLevel();

function doJump(){ if(player.onGround && !gameOver){ player.vy=-15.5; player.onGround=false; playJump(); } }
function hitEnemy(){ enemies.forEach(e=>{ if(e.alive && Math.abs(e.x-player.x)<70 && Math.abs(e.y-player.y)<60){ e.alive=false; score+=100; playHit(); updateHUD(); } }); if(bowser && bowser.alive && Math.abs(bowser.x-player.x)<120){ bowser.hp--; playHit(); if(bowser.hp<=0){ bowser.alive=false; score+=1000; playWin(); setTimeout(()=>{ alert('قتلت باوزر! فزت باللعبة كلها! 🏆🏆🏆 نقاطك: '+score); if(score>best){localStorage.setItem('pixelBest',score);} location.reload(); },300); } updateHUD(); } }
document.addEventListener('keydown',e=>{ if(e.key=='ArrowRight')keys.right=true; if(e.key=='ArrowLeft')keys.left=true; if(e.key==' '||e.key=='ArrowUp')doJump(); if(e.key.toLowerCase()=='x')hitEnemy(); });
document.addEventListener('keyup',e=>{ if(e.key=='ArrowRight')keys.right=false; if(e.key=='ArrowLeft')keys.left=false; });

function updateHUD(){ document.getElementById('coins').innerText=coinsCollected; document.getElementById('score').innerText=score; document.getElementById('lives').innerText=lives; document.getElementById('time').innerText=timeLeft; }
setInterval(()=>{ if(started && !gameOver && !won){ timeLeft--; updateHUD(); if(timeLeft<=0) die(); if(starMode){ starTimer--; if(starTimer<=0) starMode=false; } } },1000);
function die(){ playDie(); lives--; updateHUD(); if(lives<=0){ gameOver=true; setTimeout(()=>{ alert('انتهت اللعبة! 😢 نقاطك: '+score); location.reload(); },500); } else { player.x=60; player.y=300; player.vy=0; camX=0; } }
function collide(px,py,w,h){ let hits=[]; [...blocks,...questionBlocks].forEach(b=>{ if(px<b.x+b.w && px+w>b.x && py<b.y+b.h && py+h>b.y) hits.push(b); }); return hits; }

function update(){
  if(!started||gameOver||won) return;
  let speed=5.2; if(keys.right){player.x+=speed;player.dir=1;} if(keys.left){player.x-=speed;player.dir=-1;} if(player.x<0)player.x=0;
  player.vy+=0.75; if(player.vy>16)player.vy=16; player.y+=player.vy; player.onGround=false;
  collide(player.x,player.y,player.w,player.h).forEach(b=>{
    if(player.vy>0 && player.y+player.h-b.y<25){ player.y=b.y-player.h; player.vy=0; player.onGround=true; }
    else if(player.vy<0 && b.y+b.h-player.y<25){ player.y=b.y+b.h; player.vy=0; if(b.type=='brick'){ blocks.splice(blocks.indexOf(b),1); score+=50; playBreak(); updateHUD(); } if(b.hit!==undefined && !b.hit){ b.hit=true; score+=100; coinsCollected++; playCoin(); updateHUD(); } }
  });
  collide(player.x,player.y,player.w,player.h).forEach(b=>{ if(player.dir==1) player.x=b.x-player.w; else player.x=b.x+b.w; });
  if(player.y>540){ die(); return; }
  player.frameTimer++; if(player.frameTimer>6){player.frameTimer=0; player.frame=(player.frame+1)%8;}
  if(!player.onGround) player.state=player.vy<0?3:4; else if(keys.left||keys.right) player.state=player.dir==1?0:1; else player.state=2;
  camX=player.x-200; if(camX<0)camX=0; if(camX>COLS*TILE-960)camX=COLS*TILE-960;
  coinsArr.forEach(c=>{ if(!c.taken && Math.abs(c.x-player.x)<40 && Math.abs(c.y-player.y)<50){ c.taken=true; coinsCollected++; score+=10; playCoin(); updateHUD(); } });
  stars.forEach(s=>{ if(!s.taken && Math.abs(s.x-player.x)<40 && Math.abs(s.y-player.y)<50){ s.taken=true; starMode=true; starTimer=10; score+=200; playStar(); updateHUD(); alert('أخذت النجمة! ⭐ انت الآن لا تُقهر 10 ثواني!'); } });
  enemies.forEach(e=>{ if(!e.alive)return; e.x+=e.dir*1.4; if(collide(e.x,e.y,e.w,e.h).length) e.dir*=-1; if(Math.abs(e.x-player.x)<38 && Math.abs(e.y-player.y)<48){ if(starMode){ e.alive=false; score+=100; playHit(); updateHUD(); } else if(player.vy>2 && player.y<e.y){ e.alive=false; player.vy=-10; score+=100; playHit(); updateHUD(); } else die(); } });
  if(bowser && bowser.alive){ bowser.x+=bowser.dir*1.2; if(bowser.x<flagX-400) bowser.dir=1; if(bowser.x>flagX-50) bowser.dir=-1; if(Math.abs(bowser.x-player.x)<80 && Math.abs(bowser.y-player.y)<80){ if(starMode){ bowser.hp--; playHit(); if(bowser.hp<=0){ bowser.alive=false; score+=1000; playWin(); setTimeout(()=>{alert('قتلت باوزر بالنجمة! 🏆'); location.reload();},200);} } else die(); } }
  if(player.x>flagX){ if(level==1){ level=2; score+=500; alert('خلصت المرحلة 1! 🎉 هلا مرحلة باوزر، دير بالك!'); buildLevel(); player.x=60; player.y=300; } else { won=true; score+=1000; playWin(); updateHUD(); setTimeout(()=>{alert('فزت باللعبة كلها! 🏆🏆'); if(score>best) localStorage.setItem('pixelBest',score); location.reload();},300); } }
}

function draw(){
  ctx.clearRect(0,0,960,540);
  ctx.fillStyle= level==1 ? '#5EB6FF' : '#2B0000'; ctx.fillRect(0,0,960,540);
  ctx.fillStyle='#fff'; for(let i=0;i<6;i++){ let cx=(i*500-camX*0.3)%2500; if(cx<-100)cx+=2500; ctx.beginPath(); ctx.ellipse(cx,70+i*25,55,22,0,0,Math.PI*2); ctx.fill(); }
  ctx.save(); ctx.translate(-camX,0);
  blocks.forEach(b=>{ if(b.type=='ground'){ ctx.fillStyle= level==1 ? '#8B5A2B' : '#444'; ctx.fillRect(b.x,b.y,b.w,b.h); ctx.fillStyle= level==1 ? '#2ECC71' : '#222'; ctx.fillRect(b.x,b.y,b.w,10); } else { ctx.fillStyle='#D2691E'; ctx.fillRect(b.x,b.y,b.w,b.h); ctx.strokeStyle='#000'; ctx.strokeRect(b.x,b.y,b.w,b.h); } });
  questionBlocks.forEach(b=>{ ctx.fillStyle=b.hit?'#8B5A2B':'#F1C40F'; ctx.fillRect(b.x,b.y,b.w,b.h); ctx.fillStyle='#000'; ctx.font='bold 28px Arial'; ctx.fillText(b.hit?'':'?',b.x+14,b.y+32); });
  coinsArr.forEach(c=>{ if(!c.taken){ ctx.font='28px Arial'; ctx.fillText('🪙',c.x,c.y+28); } });
  stars.forEach(s=>{ if(!s.taken){ ctx.font='32px Arial'; ctx.fillText('⭐',s.x,s.y+30); } });
  ctx.fillStyle='#2ECC71'; ctx.fillRect(800,340,70,120); ctx.fillRect(790,320,90,30); ctx.fillRect(1500,340,70,120); ctx.fillRect(1490,320,90,30);
  enemies.forEach(e=>{ if(e.alive){ ctx.font='38px Arial'; ctx.fillText('🍄',e.x,e.y+38); } });
  if(bowser && bowser.alive){ ctx.font='90px Arial'; ctx.fillText('🐉',bowser.x,bowser.y+90); ctx.fillStyle='#fff'; ctx.fillRect(bowser.x,bowser.y-10,90,10); ctx.fillStyle='#E74C3C'; ctx.fillRect(bowser.x,bowser.y-10,90*(bowser.hp/5),10); }
  ctx.fillStyle='#fff'; ctx.fillRect(flagX,80,5,380); ctx.fillStyle= level==1 ? '#2ECC71' : '#E74C3C'; ctx.beginPath(); ctx.moveTo(flagX,80); ctx.lineTo(flagX+90,110); ctx.lineTo(flagX,140); ctx.fill(); ctx.fillStyle='#8B5A2B'; ctx.fillRect(flagX-10,460,25,40);
  if(imgLoaded){ let sx=player.frame*150, sy=player.state*150; ctx.save(); if(starMode){ ctx.shadowColor='#FFD93D'; ctx.shadowBlur=20; } if(player.dir==-1){ ctx.translate(player.x+player.w,player.y); ctx.scale(-1,1); ctx.drawImage(img,sx,sy,150,150,0,0,player.w,player.h); } else ctx.drawImage(img,sx,sy,150,150,player.x,player.y,player.w,player.h); ctx.restore(); } else { ctx.fillStyle='#2E7CF6'; ctx.fillRect(player.x,player.y,player.w,player.h); }
  ctx.restore();
  if(starMode){ ctx.fillStyle='#FFD93D'; ctx.font='bold 18px Arial'; ctx.fillText('⭐ لا تُقهر! '+starTimer,10,30); }
  if(gameOver){ ctx.fillStyle='#000c'; ctx.fillRect(0,0,960,540); ctx.fillStyle='#fff'; ctx.font='bold 40px Arial'; ctx.fillText('GAME OVER',350,270); }
}
function loop(){ update(); draw(); requestAnimationFrame(loop); } loop();
function startGame(){ document.getElementById('startScreen').style.display='none'; started=true; getAudio(); startMusic(); }
updateHUD();
</script>
</body>
    <!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>بيكس كويست - اللعبة الكاملة</title>
<style>
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
body{margin:0;background:#111;overflow:hidden;font-family:Tahoma,sans-serif;user-select:none}
#wrap{width:100vw;height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;background:#111}
canvas{background:#5EB6FF;width:100%;max-width:1000px;height:auto;aspect-ratio:16/9;border:4px solid #000;image-rendering:pixelated}
#hud{width:100%;max-width:1000px;display:flex;justify-content:space-between;background:#000;color:#fff;padding:8px 12px;font-weight:900;font-size:16px}
#hud span{color:#FFD93D}
#controls{width:100%;max-width:1000px;display:flex;justify-content:space-between;padding:12px 10px}
#controls div{display:flex;gap:10px}
.btn{width:70px;height:70px;border-radius:50%;border:3px solid #fff;background:#222;color:#fff;font-size:30px}
.btn:active{background:#E74C3C}
.btn.jump{width:85px;height:85px;background:#E74C3C}
#startScreen{position:fixed;inset:0;background:#000c;display:flex;flex-direction:column;align-items:center;justify-content:center;color:#fff;z-index:100;text-align:center;padding:20px}
#startScreen h1{font-size:42px;margin:5px;color:#FFD93D;text-shadow:4px 4px 0 #E74C3C}
#startScreen p{font-size:18px;line-height:1.8}
#startBtn{padding:16px 40px;font-size:24px;background:#2ECC71;border:none;border-radius:15px;font-weight:900;margin-top:15px}
</style>
</head>
<body>
<div id="startScreen">
<h1>⭐ بيكس كويست ⭐</h1>
<p>البطل: الشاب بالهودي الأزرق<br>اجمع العملات، اكسر البلوكات، اقفز على الأعداء<br>ووصل للعلم عشان تفوز!</p>
<p>🎮 كمبيوتر: أسهم + مسافة للقفز<br>📱 جوال: الأزرار اللي تحت</p>
<button id="startBtn" onclick="startGame()">ابدأ اللعب ▶</button>
</div>
<div id="wrap">
<div id="hud"><div>🪙 عملات: <span id="coins">0</span> | ⭐ نقاط: <span id="score">0</span></div><div>❤️ <span id="lives">3</span> | ⏱️ <span id="time">300</span> | عالم 1-1</div></div>
<canvas id="game" width="960" height="540"></canvas>
<div id="controls"><div><button class="btn" ontouchstart="keys.left=true" ontouchend="keys.left=false" onmousedown="keys.left=true" onmouseup="keys.left=false">◀</button><button class="btn" ontouchstart="keys.right=true" ontouchend="keys.right=false" onmousedown="keys.right=true" onmouseup="keys.right=false">▶</button></div><div><button class="btn" onclick="hitEnemy()">👊</button><button class="btn jump" onclick="doJump()">⬆</button></div></div>
</div>
<script>
const canvas=document.getElementById('game');
const ctx=canvas.getContext('2d');
const TILE=48;
let keys={left:false,right:false};
let started=false, gameOver=false, won=false;
let score=0, coinsCollected=0, lives=3, timeLeft=300, camX=0;

// صورة اللاعب - لوحة الحركات 150x150
const img=new Image(); img.src='player.png';
let imgLoaded=false; img.onload=()=>imgLoaded=true;

const LEVEL=[
"                                                                                                    ",
"                                                                                                    ",
"                                                                                                    ",
"                                                                                                    ",
"                      ?                    ? ? ?              C C C                               ",
"               ?         C C C           ? ? ? ?            ########                             ",
"        C     ###        #####                    C C                               F              ",
"       ###                         E      E                    E          E                     ",
"  P             ? ? ? ?      E        #########          #########        #########     #########",
"XXXXXXXXXXXXXXXXXXXX  XXXX  XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
"XXXXXXXXXXXXXXXXXXXX  XXXX  XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
];
let ROWS=LEVEL.length, COLS=LEVEL[0].length;
let blocks=[], enemies=[], coinsArr=[], questionBlocks=[], flagX=0;
let player={x:60,y:300,w:38,h:54,vy:0,onGround:false,dir:1,frame:0,frameTimer:0,state:2};

function buildLevel(){
  blocks=[]; enemies=[]; coinsArr=[]; questionBlocks=[];
  for(let y=0;y<ROWS;y++){
    for(let x=0;x<COLS;x++){
      let ch=LEVEL[y][x]; let px=x*TILE, py=y*TILE;
      if(ch=='X') blocks.push({x:px,y:py,w:TILE,h:TILE,type:'ground'});
      if(ch=='#') blocks.push({x:px,y:py,w:TILE,h:TILE,type:'brick'});
      if(ch=='?') questionBlocks.push({x:px,y:py,w:TILE,h:TILE,hit:false});
      if(ch=='C') coinsArr.push({x:px+10,y:py+5,w:28,h:28,taken:false});
      if(ch=='E') enemies.push({x:px,y:py+8,w:36,h:40,dir:-1,alive:true,vy:0});
      if(ch=='P') {player.x=px; player.y=py;}
      if(ch=='F') flagX=px;
    }
  }
}
buildLevel();

function doJump(){ if(player.onGround && !gameOver){ player.vy=-15.5; player.onGround=false; } }
function hitEnemy(){ enemies.forEach(e=>{ if(e.alive && Math.abs(e.x-player.x)<70 && Math.abs(e.y-player.y)<60){ e.alive=false; score+=100; updateHUD(); } }); }
document.addEventListener('keydown',e=>{ if(e.key=='ArrowRight')keys.right=true; if(e.key=='ArrowLeft')keys.left=true; if(e.key==' '||e.key=='ArrowUp')doJump(); if(e.key.toLowerCase()=='x')hitEnemy(); });
document.addEventListener('keyup',e=>{ if(e.key=='ArrowRight')keys.right=false; if(e.key=='ArrowLeft')keys.left=false; });

function updateHUD(){ document.getElementById('coins').innerText=coinsCollected; document.getElementById('score').innerText=score; document.getElementById('lives').innerText=lives; document.getElementById('time').innerText=timeLeft; }
setInterval(()=>{ if(started && !gameOver && !won){ timeLeft--; updateHUD(); if(timeLeft<=0) die(); } },1000);

function die(){
  lives--; updateHUD();
  if(lives<=0){ gameOver=true; setTimeout(()=>{ alert('انتهت اللعبة! 😢 نقاطك: '+score); location.reload(); },100); }
  else { player.x=60; player.y=300; player.vy=0; camX=0; }
}

function collide(px,py,w,h){
  let hits=[];
  [...blocks,...questionBlocks].forEach(b=>{
    if(px<b.x+b.w && px+w>b.x && py<b.y+b.h && py+h>b.y) hits.push(b);
  });
  return hits;
}

function update(){
  if(!started||gameOver||won) return;
  let speed=5.2;
  if(keys.right){ player.x+=speed; player.dir=1; }
  if(keys.left){ player.x-=speed; player.dir=-1; }
  if(player.x<0) player.x=0;

  // جاذبية
  player.vy+=0.75; if(player.vy>16) player.vy=16;
  player.y+=player.vy;
  player.onGround=false;

  // تصادم عمودي
  collide(player.x,player.y,player.w,player.h).forEach(b=>{
    if(player.vy>0 && player.y+player.h-b.y<25){ player.y=b.y-player.h; player.vy=0; player.onGround=true; }
    else if(player.vy<0 && b.y+b.h-player.y<25){
      player.y=b.y+b.h; player.vy=0;
      if(b.type=='brick'){ blocks.splice(blocks.indexOf(b),1); score+=50; updateHUD(); }
      if(b.hit!==undefined && !b.hit){ b.hit=true; score+=100; coinsCollected++; updateHUD(); }
    }
  });
  // تصادم أفقي
  collide(player.x,player.y,player.w,player.h).forEach(b=>{
    if(player.dir==1) player.x=b.x-player.w;
    else player.x=b.x+b.w;
  });

  // وقع في حفرة
  if(player.y>540){ die(); return; }

  // أنيميشن
  player.frameTimer++;
  if(player.frameTimer>6){ player.frameTimer=0; player.frame=(player.frame+1)%8; }
  if(!player.onGround){ player.state = player.vy<0 ? 3 : 4; }
  else if(keys.left||keys.right){ player.state = player.dir==1 ? 0 : 1; }
  else player.state=2;

  // كاميرا
  camX=player.x-200; if(camX<0)camX=0; if(camX>COLS*TILE-960)camX=COLS*TILE-960;

  // عملات
  coinsArr.forEach(c=>{ if(!c.taken && Math.abs(c.x-player.x)<40 && Math.abs(c.y-player.y)<50){ c.taken=true; coinsCollected++; score+=10; updateHUD(); } });

  // أعداء
  enemies.forEach(e=>{
    if(!e.alive) return;
    e.x+=e.dir*1.4;
    let hit=collide(e.x,e.y,e.w,e.h);
    if(hit.length) e.dir*=-1;
    // اصطدام مع اللاعب
    if(Math.abs(e.x-player.x)<38 && Math.abs(e.y-player.y)<48){
      if(player.vy>2 && player.y < e.y){ e.alive=false; player.vy=-10; score+=100; updateHUD(); }
      else { die(); }
    }
  });

  // علم النهاية
  if(player.x>flagX){ won=true; score+=1000; updateHUD(); setTimeout(()=>{ alert('فزتتتت! 🏆🏆 نقاطك: '+score); location.reload(); },200); }
}

function draw(){
  ctx.clearRect(0,0,960,540);
  ctx.fillStyle='#5EB6FF'; ctx.fillRect(0,0,960,540);
  // غيوم
  ctx.fillStyle='#fff';
  for(let i=0;i<6;i++){ let cx=(i*500 - camX*0.3)%2500; if(cx<-100)cx+=2500; ctx.beginPath(); ctx.ellipse(cx,70+i*25,55,22,0,0,Math.PI*2); ctx.fill(); }
  ctx.save(); ctx.translate(-camX,0);
  // بلوكات
  blocks.forEach(b=>{
    if(b.type=='ground'){ ctx.fillStyle='#8B5A2B'; ctx.fillRect(b.x,b.y,b.w,b.h); ctx.fillStyle='#2ECC71'; ctx.fillRect(b.x,b.y,b.w,10); }
    else { ctx.fillStyle='#D2691E'; ctx.fillRect(b.x,b.y,b.w,b.h); ctx.strokeStyle='#000'; ctx.strokeRect(b.x,b.y,b.w,b.h); }
  });
  questionBlocks.forEach(b=>{ ctx.fillStyle=b.hit?'#8B5A2B':'#F1C40F'; ctx.fillRect(b.x,b.y,b.w,b.h); ctx.fillStyle='#000'; ctx.font='bold 28px Arial'; ctx.fillText(b.hit?'':'?',b.x+14,b.y+32); });
  // عملات
  coinsArr.forEach(c=>{ if(!c.taken){ ctx.font='28px Arial'; ctx.fillText('🪙',c.x,c.y+28); } });
  // أنابيب
  ctx.fillStyle='#2ECC71'; ctx.fillRect(800,340,70,120); ctx.fillRect(790,320,90,30);
  ctx.fillRect(1500,340,70,120); ctx.fillRect(1490,320,90,30);
  // أعداء
  enemies.forEach(e=>{ if(e.alive){ ctx.font='38px Arial'; ctx.fillText('🍄',e.x,e.y+38); } });
  // العلم
  ctx.fillStyle='#fff'; ctx.fillRect(flagX,80,5,380);
  ctx.fillStyle='#2ECC71'; ctx.beginPath(); ctx.moveTo(flagX,80); ctx.lineTo(flagX+90,110); ctx.lineTo(flagX,140); ctx.fill();
  ctx.fillStyle='#8B5A2B'; ctx.fillRect(flagX-10,460,25,40);
  // اللاعب
  if(imgLoaded){
    let sx=player.frame*150, sy=player.state*150;
    ctx.save();
    if(player.dir==-1){ ctx.translate(player.x+player.w,player.y); ctx.scale(-1,1); ctx.drawImage(img,sx,sy,150,150,0,0,player.w,player.h); }
    else ctx.drawImage(img,sx,sy,150,150,player.x,player.y,player.w,player.h);
    ctx.restore();
  } else {
    ctx.fillStyle='#2E7CF6'; ctx.fillRect(player.x,player.y,player.w,player.h);
    ctx.fillStyle='#000'; ctx.fillRect(player.x+8,player.y+8,22,10);
  }
  ctx.restore();
  // لو خسرت
  if(gameOver){ ctx.fillStyle='#000c'; ctx.fillRect(0,0,960,540); ctx.fillStyle='#fff'; ctx.font='bold 40px Arial'; ctx.fillText('GAME OVER',350,270); }
}

function loop(){ update(); draw(); requestAnimationFrame(loop); }
loop();
function startGame(){ document.getElementById('startScreen').style.display='none'; started=true; }
updateHUD();
</script>
</body>
</html>
</html>
