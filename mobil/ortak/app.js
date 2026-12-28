'use strict';
const ana = document.querySelector('main'), menu = document.querySelector('nav');
const web=!window.Android && !window.webkit?.messageHandlers?.telefon && location.protocol.startsWith('http');
const bulutAdresi=ad=>/^[a-z0-9-]{1,63}\.trycloudflare\.com$/.test(ad);
let ip=web?location.hostname:'', iz='', oturum='', veri=null, sayfa='ana', no='', filtre=0;
let sirada=null, bekleyen=null, harita=null, zaman, sonIcerik='', cevrimdisi=false;
const ikonlar={
  tema:'M12 3a9 9 0 1 1-0.01 0M12 3v18M8 6v12M5 9v6',
  tarama:'M3 8V4H8M16 4H21V8M3 16V20H8M16 20H21V16M5 12H19M8 8H10M14 8H16M8 16H10M14 16H16',
  konum:'M12 22C10 20 4 14 4 9A8 8 0 0 1 20 9C20 14 14 20 12 22ZM15 9A3 3 0 1 1 9 9A3 3 0 1 1 15 9',
  kutu:'M3 7 12 2 21 7V17L12 22 3 17ZM3 7 12 12 21 7M12 12V22M7.5 4.5 16.5 9.5',
  ev:'M3 10 12 3 21 10V21H15V14H9V21H3Z',
  arac:'M2 17V5H15V17M2 17H4M8 17H16M15 9H19L22 13V17H20M8 17A2 2 0 1 1 4 17A2 2 0 1 1 8 17M20 17A2 2 0 1 1 16 17A2 2 0 1 1 20 17',
  bildirim:'M4 17H20L18 14V9A6 6 0 0 0 6 9V14ZM10 20Q12 23 14 20',
  profil:'M16 7A4 4 0 1 1 8 7A4 4 0 1 1 16 7M4 21V19C4 11 20 11 20 19V21',
  geri:'M20 12H4M11 5 4 12 11 19', ileri:'M9 5 16 12 9 19',
  yenile:'M20 9A8 8 0 1 0 19 16M20 3V9H14',
  rota:'M4 5 10 3 15 5 21 3V19L15 21 10 19 4 21ZM10 3V19M15 5V21',
  tik:'M4 13 9 18 20 6', saat:'M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12M12 7V12L15 14'
};
function simge(ad){
  return '<svg class="simge" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path d="'+ikonlar[ad]+'"/></svg>';
}
function metin(s){
  return String(s??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;');
}
const marka=`<div class="marka">
  <svg viewBox="0 0 40 40" aria-hidden="true">
    <path fill="#ffad4b" d="M20 1 38 10.5 20 21 2 10.5Z"/>
    <path fill="#ff762e" d="M2 10.5 20 21V39L2 28.5Z"/>
    <path fill="#d74916" d="M38 10.5 20 21V39L38 28.5Z"/>
    <path fill="#fff3cd" d="M10 6.3 15 3.6 33 13.4v7l-5 3v-7Z"/>
  </svg>TK Kargo</div>`;
const sahne=`<svg class="sahne" viewBox="0 0 170 108" aria-hidden="true">
  <path d="M0 78H32L72 26H96L140 82H180" fill="none" stroke="currentColor" stroke-width="2"/>
  <g fill="#174451" stroke="currentColor" stroke-width="3">
    <circle cx="32" cy="78" r="5"/><circle cx="96" cy="26" r="5"/><circle cx="140" cy="82" r="5"/>
  </g></svg>`;
const temaTusu='<button class="yuvarlak" aria-label="Tema seç" data-tema="1">'+simge('tema')+'</button>';
const temaPenceresi=document.querySelector('#tema');
let tema=window.Android?.tema?.()??window.kargoTema??0;
function temaUygula(){
  const saat=new Date().getHours();
  const koyu=tema===1 || tema===2 && (saat>=19 || saat<7);
  document.documentElement.classList.toggle('koyu',koyu);
  temaPenceresi.querySelectorAll('button[value]').forEach(b=>b.setAttribute('aria-pressed',Number(b.value)===tema));
}
temaPenceresi.addEventListener('click',e=>{
  const tus=e.target.closest('button[value]');
  if(!tus)return temaPenceresi.close();
  tema=Number(tus.value);
  temaUygula();
  window.Android?.temaSec?.(tema);
  window.webkit?.messageHandlers?.telefon?.postMessage({islem:'tema',secim:String(tema)});
  temaPenceresi.close();
});
temaUygula();
setInterval(temaUygula,30000);

function bildir(mesaj){
  const alan=document.querySelector('#uyari');
  alan.textContent=mesaj;
  alan.hidden=false;
  clearTimeout(zaman);
  zaman=setTimeout(()=>alan.hidden=true,3800);
}
let teslimTarama='';
let alimNo='';
function qrOkundu(deger){
  if(!oturum) return eslestir(deger);
  if(!veri.kurye) return;
  if(deger?.startsWith('SUNUM|')) return iste('panel',{ornekQr:deger.slice(6)});
  if(bekleyen==='panel'){sirada=()=>qrOkundu(deger);return}
  if(!deger) return bildir('Tarama yapılamadı. Kodu elle de girebilirsiniz.');
  const iade=deger.match(/^iade\/(I-[0-9]+)\/[a-f0-9]{32}$/);
  if(alimNo || iade){
    const gorev=veri.alimlar?.find(i=>i.no===iade?.[1] && (!alimNo || i.no===alimNo));
    alimNo='';
    if(!gorev) return bildir('Bu görev için müşterinin iade QR kodunu okutun.');
    return onayla('Paketi teslim aldınız mı?',gorev.ad+' · '+gorev.urun+'\nPaket mağazaya teslim edilmek üzere zimmetinize geçecek.',
      'Teslim aldım',()=>iste('iadeAl',{no:gorev.no,qr:deger}),false,gorev.no);
  }
  const teslim=deger.match(/^teslim\/(TK-[0-9]+)\/[a-f0-9]{32}$/);
  const paket=deger.match(/^(?:takip\/)?(TK-[0-9]+)$/i);
  if(!teslim&&!paket) return bildir('Paket veya teslimat QR kodunu okutun.');
  const numara=(teslim||paket)[1].toUpperCase();
  const gorev=veri.liste.find(k=>k.no===numara);
  if(!gorev) return bildir('Bu paket görev listenizde bulunmuyor.');
  if(sayfa==='detay'){
    if(paket && gorev.goz && no===numara){
      ana.querySelector('[name=etiket]').value=numara;
      return bildir('Paket doğrulandı. Yerleştirmeyi onaylayın.');
    }
    if(!teslim) return bildir('Bu paket etiketi. Alıcının teslimat QR kodunu okutun.');
    if(no!==numara) return bildir('QR kodu başka bir pakete ait.');
  }
  if(teslim && (!gorev.zimmet || gorev.iade || gorev.sorun))
    return bildir('Bu paket şu anda teslime uygun değil.');
  teslimTarama=teslim?deger:'';
  if(sayfa!=='detay') return detayAc(numara);
  goster(false);
  ana.querySelector('[data-form="teslim"]')?.scrollIntoView({block:'center'});
}
function tara(iade=''){
  alimNo=iade;
  if(window.Android) Android.tara();
  else if(window.webkit?.messageHandlers?.telefon) webkit.messageHandlers.telefon.postMessage({islem:'tara'});
  else if(web) kameraAc();
  else qrOkundu('');
}

const kamera=document.querySelector('#kamera');
const video=kamera.querySelector('video');
kamera.querySelector('button').onclick=()=>kamera.close();
function kamerayiDurdur(){
  video.srcObject?.getTracks().forEach(t=>t.stop());
  video.srcObject=null;
}
kamera.addEventListener('close',kamerayiDurdur);
async function kameraAc(){
  if(kamera.open)return;
  kamera.showModal();
  try{
    if(!window.jsQR) await new Promise((ok,hata)=>{
      const script=document.createElement('script');
      script.src='/jsQR.js';script.onload=ok;script.onerror=hata;
      document.head.append(script);
    });
    if(!kamera.open)return;
    const akis=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});
    if(!kamera.open){akis.getTracks().forEach(t=>t.stop());return}
    video.srcObject=akis;
    await video.play();
    const kare=document.createElement('canvas');
    kare.width=kare.height=480;
    const ctx=kare.getContext('2d',{willReadFrequently:true});
    function oku(){
      if(!kamera.open||video.srcObject!==akis)return;
      const w=video.videoWidth,h=video.videoHeight,n=Math.min(w,h);
      if(n){
        ctx.drawImage(video,(w-n)/2,(h-n)/2,n,n,0,0,480,480);
        const qr=window.jsQR(ctx.getImageData(0,0,480,480).data,480,480,{inversionAttempts:'dontInvert'});
        if(qr){kamera.close();qrOkundu(qr.data);return}
      }
      setTimeout(oku,180);
    }
    oku();
  }catch{
    if(kamera.open){kamera.close();bildir('Kamera açılamadı. Tarayıcıdaki kamera iznini kontrol edin.')}
  }
}
function eslestir(deger){
  if(oturum) return;
  const form=ana.querySelector('form');
  const parca=deger.split('|');
  if(parca.length!==3 || parca[0]!=='TK1' || !adresGecerli(parca[1]) || !/^[a-f0-9]{24}$/.test(parca[2])){
    form.querySelector('details').open=true;
    bildir(deger?'TK Kargo bağlantı kodunu okutun.':'Tarama yapılamadı. Kamera iznini kontrol edin veya elle girin.');
    return;
  }
  form.elements.ip.value=parca[1];
  form.elements.kod.value=parca[2];
  form.querySelector('details').open=false;
  document.querySelector('#eslesme').textContent=parca[1]+' · QR okundu';
  form.elements.ad.focus();
}
function adresGecerli(adres){
  if(bulutAdresi(adres) || web && adres===location.hostname) return true;
  return /^\d{1,3}(\.\d{1,3}){3}$/.test(adres) && adres.split('.').every(x=>Number(x)<=255);
}
let konumTakibi;
let paylasim=false, olcum=null, kapatBekliyor=false;
function gpsHata(mesaj){
  if(!paylasim) return;
  gpsSec(false);
  bildir(mesaj);
}
function gpsOlcum(enlem,boylam,dogruluk,zaman){
  if(!paylasim || dogruluk>100 || dogruluk<0 || Math.abs(Date.now()-zaman)>20000) return;
  const ilk=!olcum;
  olcum={gps:'ac',enlem,boylam,dogruluk,zaman};
  if(ilk&&!bekleyen) iste('panel');
}
function gpsSec(acik){
  if(acik && (!veri?.kurye || !veri.liste.some(k=>k.sira))) return;
  paylasim=acik;
  olcum=null;
  kapatBekliyor=!acik;
  if(window.Android) Android.konum(acik);
  else if(window.webkit?.messageHandlers?.telefon)
    webkit.messageHandlers.telefon.postMessage({islem:'gps',durum:acik?'ac':'kapat'});
  else if(web && navigator.geolocation){
    if(acik) konumTakibi=navigator.geolocation.watchPosition(
      p=>gpsOlcum(p.coords.latitude,p.coords.longitude,p.coords.accuracy,p.timestamp),
      ()=>gpsHata('Konum alınamadı.'),{enableHighAccuracy:true});
    else navigator.geolocation.clearWatch(konumTakibi);
  }
  else if(acik) return gpsHata('Konum özelliği telefonda kullanılabilir.');
  if(!bekleyen && !acik && oturum) iste('panel');
  if(veri) goster(false);
}
function gpsKart(){
  if(!veri.kurye || !veri.liste.some(k=>k.sira)) return '';
  const hazir=olcum && Date.now()-olcum.zaman<20000;
  return `<section class="gps"><div class="satir">${simge('konum')}<b>${paylasim?(hazir?'GPS paylaşımı açık':'Konum bekleniyor'):'Canlı konum'}</b></div>
    <small>${paylasim?'Uygulama arka plana geçince paylaşım durur.':'Aktif rotanızda konumunuzu yönetici ve kargoyu takip eden kişilerle paylaşın.'}</small>
    <button class="tus ${paylasim?'tehlike':'ikincil'}" data-gps="${paylasim?'kapat':'ac'}">${paylasim?'Paylaşımı durdur':'Konumumu paylaş'}</button></section>`;
}
const ios=window.webkit?.messageHandlers?.telefon;
let izleyici=false;
let kuyruk=[], gonderilen=null, sonIz='', sonAn=0;
function baglantiKur(adres,parmak){ip=adres;iz=parmak}
function sakla(){
  if(ios && veri?.kuyrukAd && !veri.sunum)
    ios.postMessage({islem:'kuyruk',ad:veri.kuyrukAd,liste:JSON.stringify(kuyruk)});
}
function islemiDene(){
  if(onay.open || !kuyruk.length || !veri?.kurye || bekleyen || cevrimdisi || document.hidden)return;
  const ilk=kuyruk[0];
  const gorev=veri.liste.find(k=>k.no===ilk.no);
  if(gorev?.surum!==ilk.surum || Date.now()-ilk.zaman>30*60*1000){
    kuyruk.shift();sakla();
    bildir(ilk.no+' değişti veya süre doldu. Son durumu kontrol edin.');
    return;
  }
  iste(ilk.islem,{...ilk.alanlar,no:ilk.no,surum:ilk.surum});
}
function etkinlik(){
  if(!ios)return;
  const k=veri?.liste.filter(k=>!veri.kurye && k.alici && k.onceki!=null && !k.kapali)
    .sort((a,b)=>(a.dakika??Infinity)-(b.dakika??Infinity))[0];
  const ozet={islem:'izle',no:k?.no||'',sira:String(k?.onceki??''),dk:String(k?.dakika??'')};
  const iz=JSON.stringify(ozet);
  if(iz!==sonIz || (k && Date.now()-sonAn>60000)){
    ios.postMessage(ozet);sonIz=iz;sonAn=Date.now();
  }
}
function giris(){
  teslimTarama='';
  if(paylasim) gpsSec(false);
  kapatBekliyor=false;
  oturum=''; veri=null; no=''; filtre=0; sayfa='ana'; harita=null; sonIcerik='';
  document.body.className='giris';
  delete document.body.dataset.vakit;
  menu.replaceChildren();
  ana.innerHTML=`<header>${marka}${temaTusu}</header>
  <section class="manzara">${sahne}<h1>Hoş geldiniz</h1><p>Müşteri ve kurye girişi</p></section>
  <form data-form="giris">
  ${web?'<input type="hidden" name="ip"><label>Eşleştirme kodu<input type="password" name="kod" autocomplete="off" placeholder="24 karakterli kod" required></label>':`
  <h2>Bağlantı</h2>
  <button type="button" class="tara satir" data-tara="1"><span class="kutu">${simge('tarama')}</span>
  <span class="buyut">QR kodu tara<small id="eslesme">Masaüstünden “Telefon bağla”yı açın.</small></span>${simge('ileri')}</button>
  <details class="elle"><summary>Bağlantı bilgilerini elle gir</summary>
  <label>Bilgisayar veya sunucu adresi<input name="ip" autocapitalize="none" spellcheck="false" placeholder="192.168.1.10" value="${metin(ip)}"></label>
  <label>Eşleştirme kodu<input name="kod" autocomplete="off" autocapitalize="none" spellcheck="false" placeholder="24 karakterli kod"></label></details>`}
  <h2>Hesap bilgileri</h2>
  <label>Kullanıcı adı<input name="ad" autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="Müşteri veya kurye" required></label>
  <label>Parola<input type="password" name="parola" autocomplete="current-password" placeholder="Parolanız" required></label>
  ${ios?'<label class="satir"><input type="checkbox" id="kaydet" style="width:20px">Biyometrik giriş için bu cihazda sakla</label><button type="button" class="tus ikincil" data-yuz="1">Face ID / Touch ID ile giriş</button>':''}
  <button class="tus">Giriş yap ${simge('ileri')}</button></form>`;
  if(web && /^#[a-f0-9]{24}$/.test(location.hash)){
    ana.querySelector('[name="kod"]').value=location.hash.slice(1);
    history.replaceState(null,'',location.pathname);
  }
  window.scrollTo(0,0);
}

const onay=document.querySelector('#onay');
const kabul=onay.querySelector('[value="onay"]');
let devam=null;
onay.addEventListener('cancel',()=>devam=null);
onay.addEventListener('click',e=>{
  const tus=e.target.closest('button');
  if(!tus)return;
  const yap=devam;
  devam=null;
  onay.close();
  if(tus===kabul)yap?.();
});

function onayla(baslik,ozet,eylem,yap,kritik=false,kayit=no){
  if(onay.open)return;
  onay.querySelector('small').textContent=kayit||'TK Kargo';
  onay.querySelector('h2').textContent=baslik;
  onay.querySelector('p').textContent=ozet;
  kabul.textContent=eylem;
  kabul.classList.toggle('tehlike',kritik);
  devam=yap;
  onay.showModal();
}

function islemYap(islem,form={}){
  if(bekleyen==='panel'){
    sirada=()=>islemYap(islem,form);
    return;
  }
  const k=veri?.detay;
  const dolap=(k?.sube||'')+' şubesi'+(k?.goz?' · Göz '+k.goz:'');
  const eylemler={
    zimmet:['Paket zimmetinize alınacak',k?.ad,'Zimmete al'],
    teslim:['Teslimatı tamamlıyor musunuz?', 'Teslim alan · '+form.alan+(k?.tutar?'\nTahsilat · '+k.tutar+' TL':''),'Teslim et'],
    sorun:['Teslim edilemedi',form.neden,'Denemeyi kaydet',true],
    tekrar:['Paket yeniden dağıtıma çıkacak',k?.ad,'Dağıtıma çıkar'],
    birak:['Paketi dolaba yerleştirdiniz mi?',dolap,'Yerleştirdim'],
    dolap:['Şube dolabından teslim',dolap,'Dolap seç'],
    dolaptanAl:['Teslim alma kaydedilecek',dolap,'Teslim al'],
    sube:['Şubeden teslim alacaksınız',k?.sube+' şubesi','Şubeyi seç'],
    adres:['Teslimat tercihi değişecek','Paket kayıtlı teslimat adresine gönderilecek.','Adrese gönder'],
    puan:['Değerlendirmeniz gönderilecek',form.puan+' / 5'+(form.yorum?'\n'+form.yorum:''),'Gönder'],
    cikis:['Çıkış yapılsın mı?',veri?.ad,'Çıkış yap',true]
  };
  if(!Object.prototype.hasOwnProperty.call(eylemler,islem))return iste(islem,form);
  const [baslik,ozet,tus,kritik]=eylemler[islem];
  const id=no;
  const surum=veri.liste.find(t=>t.no===id)?.surum;
  onayla(baslik,ozet,tus,()=>{
    if(id!==no || surum!==veri?.liste.find(t=>t.no===id)?.surum)
      return bildir('Paket bilgileri değişti. Tekrar kontrol edin.');
    iste(islem,form);
  },kritik,islem==='cikis'?'':id);
}

function iste(islem, alanlar={}){
  if((onay.open||kamera.open) && islem==='panel')return;
  if(bekleyen==='panel' && islem!=='panel') {
    sirada=()=>iste(islem,alanlar);
    return;
  }
  if(bekleyen) return;
  if(islem==='cikis' && kuyruk.length) return bildir('Önce bekleyen işlemleri gönderin veya iptal edin.');
  gonderilen=null;
  if(veri?.kurye && ['zimmet','teslim','sorun','tekrar','birak'].includes(islem)){
    const id=alanlar.no||no;
    const gorev=veri.liste.find(k=>k.no===id);
    if(!gorev)return bildir('Bu görev artık listede yok.');
    if(!alanlar.surum && kuyruk.some(t=>t.no===id))return bildir('Bu paket için bekleyen işlem var.');
    alanlar.surum=gorev.surum;
    gonderilen={islem,alanlar,no:id,surum:gorev.surum,zaman:Date.now()};
  }
  bekleyen=islem;
  if(islem==='panel'&&veri?.kurye) {
    if(kapatBekliyor) {
      alanlar.gps='kapat';
      kapatBekliyor=false;
    } else if(paylasim && olcum && Date.now()-olcum.zaman<20000) Object.assign(alanlar,olcum);
  }
  if(islem!=='panel') document.querySelectorAll('.tus').forEach(b=>b.disabled=true);
  const form=new URLSearchParams({islem,oturum,no,...alanlar}).toString();
  if(window.Android) Android.gonder(ip,iz,form);
  else if(window.webkit?.messageHandlers?.telefon) ios.postMessage({ip,iz,form,kaydet:islem==='giris'&&document.querySelector('#kaydet')?.checked?'evet':'hayir'});
  else if(web) fetch('/mobil',{method:'POST',body:new URLSearchParams(form),redirect:'error',credentials:'omit'})
      .then(r=>r.ok?r.text():'').then(yanit,()=>yanit(''));
  else yanit('');
}

function yanit(cevap){
  const islem=bekleyen;
  const is=gonderilen;
  gonderilen=null;
  bekleyen=null;
  if(sirada) {
    const sonraki=sirada;
    sirada=null;
    sonraki();
    return;
  }
  document.querySelectorAll('.tus').forEach(b=>b.disabled=false);
  let sonuc;
  try{sonuc=JSON.parse(cevap)}catch{}
  if(islem==='cikis'||sonuc?.kapandi){
    oturum=''; kuyruk=[]; izleyici=false;
    giris(); etkinlik();
    if(islem!=='cikis') bildir('Oturum kapandı. Tekrar giriş yapın.');
    return;
  }
  if(!sonuc){
    cevrimdisi=true;
    if(veri) document.querySelector('.offline').hidden=false;
    if(is){
      if(!kuyruk.some(t=>t.no===is.no)) kuyruk.push(is);
      sakla();goster(false);
      return bildir('İşlem sırada. Sunucu doğrulaması bekleniyor.');
    }
    if(islem!=='panel') bildir('Bağlanılamadı. Ağ bağlantısını, adresi ve eşleştirme kodunu kontrol edin.');
    return;
  }
  cevrimdisi=false;
  if(is && kuyruk.some(t=>t.no===is.no)){
    kuyruk=kuyruk.filter(t=>t.no!==is.no);sakla();
  }
  if(sonuc.hata){
    if(islem==='teslim' && teslimTarama) {
      teslimTarama='';
      goster(false);
    }
    if(islem==='panel'&&paylasim) gpsSec(false);
    bildir(sonuc.hata);
    return;
  }
  if(sayfa==='rota'&&!sonuc.detay) no='';
  if(sonuc.oturum) oturum=sonuc.oturum;
  const eski=veri;
  if(sonuc.ornekTur && !eski?.ornekTur && izleyici) bildir('Sunum · Kurye kapıda, sıra sizde.');
  veri=sonuc;
  if(sonuc.oturum && veri.kurye && !veri.sunum && sonuc.bekleyenler){
    try {kuyruk=JSON.parse(sonuc.bekleyenler)} catch {kuyruk=[]}
  }
  etkinlik();
  if(!veri.detay?.zimmet || veri.detay.sorun) teslimTarama='';
  if(paylasim && !veri.liste.some(k=>k.sira)) gpsSec(false);
  if(kapatBekliyor && !bekleyen) iste('panel');
  if(eski?.mesajlar && veri.mesajlar?.length>eski.mesajlar.length) bildir(veri.mesajlar[0].metin);
  const mesajlar={dolap:'Dolap ayrıldı.',birak:'Paket dolaba yerleştirildi.',dolaptanAl:'Dolap açıldı. Teslim alındı.',zimmet:'Paket zimmetinize alındı.',teslim:'Teslimat tamamlandı.',sorun:'Teslimat denemesi kaydedildi.',tekrar:'Yeniden dağıtıma çıktı.',puan:'Değerlendirmeniz kaydedildi.',sube:'Şubeden teslim seçildi.',adres:'Adrese teslim seçildi.'};
  if(mesajlar[islem]){
    bildir(sonuc.uyari||'✓  '+mesajlar[islem]);
    sayfa='ana'; no=''; filtre=0;
  }
  if(islem==='iadeIste'){sayfa='iadeler';no='';bildir('İade talebiniz onaya gönderildi.')}
  if(islem==='iadeAl'){sayfa='ana';no='';filtre=0;bildir('İade zimmetinize alındı. Mağazaya teslim edebilirsiniz.')}
  if(islem==='takip'){no=veri.detay.no;sayfa='detay'}
  if(sayfa==='detay'&&!veri.detay&&veri.kurye){
    sayfa='ana';no='';bildir('Görev listesi değişti.');
  }
  if(sonuc.uyari) bildir(sonuc.uyari);
  goster(islem!=='panel');
  if(kuyruk.length) setTimeout(islemiDene,100);
}

function gezin(hedef){
  if(bekleyen==='panel') {sirada=()=>gezin(hedef);return}
  if(bekleyen) return;
  teslimTarama='';
  sayfa=hedef; no=''; filtre=0;
  goster(true);
  iste('panel');
}
function geri(){
  if(kamera.open){kamera.close();return true}
  if(onay.open){devam=null;onay.close();return true}
  if(temaPenceresi.open){temaPenceresi.close();return true}
  if(!oturum||sayfa==='ana') return false;
  gezin('ana');
  return true;
}
function detayAc(numara){
  if(bekleyen==='panel') {sirada=()=>detayAc(numara);return}
  if(bekleyen) return;
  no=numara; sayfa='detay'; goster(true); iste('panel');
}
function sekme(ad,ikon,yazi,adet=0){
  const secili=sayfa===ad||veri.kurye&&ad==='ana'&&sayfa==='detay';
  const sayac=adet?`<b class="sayac" aria-label="${adet} okunmamış">${Math.min(adet,99)}${adet>99?'+':''}</b>`:'';
  return `<button class="${secili?'secili':''}" data-sayfa="${ad}" aria-pressed="${secili}"><span>${simge(ikon)}${sayac}</span>${yazi}</button>`;
}
function bos(baslik,aciklama){
  return `<section class="kart bos"><span class="kutu">${simge('kutu')}</span><h3>${baslik}</h3><p>${aciklama}</p></section>`;
}
function varis(k){
  if(k.dakika==null) return 'Beklemede';
  return k.dakika===0?'Onay bekliyor':k.dakika+' dk';
}
function sure(k){
  if(k.onceki==null) return '';
  const sira=k.onceki===0?'Sıradaki':k.onceki+' teslimat';
  return `<div class="ozet"><div><small>${k.onceki===0?'Teslimat sırası':veri.kurye?'Önceki duraklar':'Önünüzde'}</small><strong>${sira}</strong></div>
    <div><small>Tahmini varış</small><strong>${varis(k)}</strong></div></div>`;
}
function vitrin(acik,atanan){
  const kurye=veri.kurye;
  const ilk=kurye?acik.find(t=>t.sira===1):acik.find(t=>t.onceki!=null);
  const gorev=kurye && !acik.length && atanan.length>0;
  const paket=ilk||acik[0]||(gorev?atanan[0]:null);
  let baslik=gorev?'Atanan görev':kurye?'Zimmetimde':'Aktif gönderi';
  let sayi=gorev?atanan.length:acik.length;
  let birim=kurye?'paket':'kargo';
  let bilgi=gorev?'Atama yapıldı':paket?'Devam ediyor':'Şu an boş';
  if(ilk && !kurye && ilk.dakika>0){
    baslik='Tahmini varış';
    sayi=ilk.dakika;
    birim='dk';
    bilgi=ilk.onceki===0?'Sıradaki sizsiniz':(ilk.onceki+1)+'. sıradasınız';
  } else if(ilk){
    baslik='Teslimat sırası';
    sayi=(kurye?ilk.sira:ilk.onceki+1)+'.';
    birim=kurye?'durak':'sıra';
    bilgi=varis(ilk);
  }
  const hedef=ilk&&kurye?'data-sayfa="rota"':paket?'data-no="'+metin(paket.no)+'"':'';
  const ad=kurye?paket?.ad:paket?.icerik;
  const alt=ilk&&kurye?paket.adres:paket?.durum;
  return `<section class="vitrin">
    <div class="manzara">${sahne}<small class="hava">${veri.hava?'Hava · '+metin(veri.hava):''}</small>
      <div class="deger"><span>${simge(kurye?'rota':ilk?'saat':'kutu')}${baslik}</span>
      <strong>${sayi} <em>${birim}</em></strong><b>${bilgi}</b></div>
    </div>
    ${paket?`<button class="hedef satir" ${hedef}>
      ${simge(kurye?'konum':'kutu')}<span class="buyut">${metin(ad)}<small>${metin(paket.no)} · ${metin(alt)}</small></span>
      <span class="ok">${ilk&&kurye?'Rota '+simge('rota'):simge('ileri')}</span></button>`:''}
  </section>`;
}
function ilerleme(k){
  const adimlar=['HAZIRLANIYOR','KABUL_EDILDI','TRANSFERDE','VARIS_SUBESINDE','DAGITIMDA','TESLIM_EDILDI'];
  const konum=adimlar.indexOf(k.asama);
  if(k.kapali || k.sorun || konum<0) return '';
  return '<div class="asamalar" aria-hidden="true">'+adimlar.map((_,i)=>i<=konum?'<i class="dolu"></i>':'<i></i>').join('')+'</div>';
}
function kart(k){
  const kurye=veri.kurye;
  const ilk=k.sira===1 || k.onceki===0;
  const durum=k.sorun?'Teslim edilemedi':k.sira?k.sira+'. durak':k.durum;
  const sube=k.sube?' · '+k.sube:'';
  const adres=kurye?k.adres:(k.alici?'Gelen':'Giden')+sube;
  const bilgi=kurye?k.kg+' kg'+sube:k.onceki===0?'Sıradaki sizsiniz':'Önünüzde '+k.onceki+' teslimat';
  const hazir=kurye&&!k.zimmet&&k.asama==='VARIS_SUBESINDE';
  const ikon=k.kapali?'tik':k.zimmet?'konum':k.asama==='TRANSFERDE'?'arac':'kutu';
  return `<button class="paket ${ilk?'siradaki':''}" data-no="${metin(k.no)}">
    <div class="satir arali"><span class="takipNo">${metin(k.no)}</span><span class="etiket ${k.kapali?'kapali':k.sorun?'bekle':''}">${hazir?'Zimmete hazır':metin(durum)}</span></div>
    <div class="satir alici"><span class="kutu">${simge(ikon)}</span>
    <div class="buyut"><h3>${metin(kurye?k.ad:k.icerik)}</h3><p>${metin(adres)}</p></div>${simge('ileri')}</div>
    ${kurye?'':ilerleme(k)}
    ${k.onceki!=null||k.sira?`<div class="alt satir arali"><small>${metin(bilgi)}</small><b class="metin">${simge('saat')} ${varis(k)}</b></div>`:''}</button>`;
}
function iadeGiris(){
  if(veri.kurye) return (veri.alimlar||[]).map(i=>`<article class="kart alim">
    <div class="satir arali"><strong>Evden iade alımı</strong><span class="etiket">${metin(i.no)}</span></div>
    <h3>${metin(i.ad)}</h3><p>${metin(i.adres)}</p>
    <div class="alt">${metin(i.siparis)} · ${metin(i.urun)}</div>
    <button class="tus" data-tara="1" data-alim="${metin(i.no)}">${simge('tarama')} İade QR’ını tara</button>
  </article>`).join('');
  const bekleyen=veri.iadeler?.filter(i=>i.qr).length;
  return `<button class="kart satir iadeGiris" data-sayfa="iadeler"><span class="kutu">${simge(bekleyen?'tarama':'yenile')}</span>
    <span class="buyut"><b>İadelerim</b><small>${bekleyen?'Evden alım için QR kodunu göster':'Envanterden iade ve talep takibi'}</small></span>${simge('ileri')}</button>`;
}

function iadeler(){
  const talepler=(veri.iadeler||[]).map(i=>`<article class="kart alim">
    <div class="satir arali"><b>${metin(i.no)} · ${metin(i.siparis)}</b><strong>${i.tutar} TL</strong></div>
    <h3>${metin(i.urun)}</h3><p>${metin(i.durum)}${i.takip?' · '+metin(i.takip):''}</p>
    ${i.qr?`<div class="qr"><details><summary class="satir"><span class="satir">${simge('tarama')} İade QR kodu</span></summary>
    <img alt="Evden iade alım QR kodu" src="data:image/png;base64,${i.qr}">
    <small>Paketi verirken yalnızca ${metin(i.kurye)} ile paylaşın.</small></details></div>`:''}
  </article>`).join('');
  const siparisler=[...new Set((veri.secenekler||[]).map(o=>o.siparis))];
  const formlar=siparisler.map(no=>{
    const secimler=veri.secenekler.filter(o=>o.siparis===no);
    const ilk=secimler[0];
    return `<form class="kart" data-form="iadeIste" data-siparis="${metin(no)}">
      <div class="satir arali"><b>${metin(no)}</b><small>Son gün · ${metin(ilk.son)}</small></div>
      <label>Ürün ve iade tutarı<select name="secim">${secimler.map(o=>`<option value="${metin(o.secim)}">${metin(o.urun)} · ${o.tutar} TL</option>`).join('')}</select></label>
      <label>İade nedeni<textarea name="neden" rows="2" maxlength="200" minlength="5" required placeholder="Örneğin, ürün hasarlı geldi"></textarea></label>
      <small>Alım adresi · ${metin(ilk.adres)}</small>
      <button class="tus">Evden iade iste ${simge('ileri')}</button></form>`;
  }).join('');
  return `<h1>İadelerim</h1>${talepler}<h2>İade edilebilir ürünler</h2><p>Envanterinizdeki ürünleri teslimden itibaren 14 gün içinde iade edebilirsiniz.</p>
    ${formlar||'<section class="kart">Şu an iadeye uygun ürün yok.</section>'}`;
}
function anaSayfa(){
  const k=veri.kurye;
  const acik=veri.liste.filter(t=>k?t.zimmet:!t.kapali);
  if(!k) acik.sort((a,b)=>(a.dakika??Number.MAX_SAFE_INTEGER)-(b.dakika??Number.MAX_SAFE_INTEGER));
  const diger=veri.liste.filter(t=>k?!t.zimmet:t.kapali);
  const gosterilen=filtre===0?acik:diger;
  return `<h1 class="merhaba">Merhaba, ${metin(veri.ad.split(' ')[0])}</h1>
    ${vitrin(acik,diger)}
    ${iadeGiris()}
    ${k?`<form class="paketBul satir" data-form="paket">
      <button class="tus" data-tara="1" type="button">${simge('tarama')} QR tara</button>
      <div class="satir"><input name="paketNo" aria-label="Takip numarası" placeholder="Takip no" autocapitalize="characters" required><button class="metin" aria-label="Paketi aç">Aç ${simge('ileri')}</button></div>
    </form>`:''}
    ${k&&paylasim?gpsKart():''}
    <div class="secimler"><button aria-pressed="${filtre===0}" class="${filtre===0?'secili':''}" data-filtre="0">${k?'Zimmetimde':'Aktif kargolar'} · ${acik.length}</button>
    <button aria-pressed="${filtre===1}" class="${filtre===1?'secili':''}" data-filtre="1">${k?'Atanan':'Geçmiş'} · ${diger.length}</button></div>
    ${gosterilen.map(kart).join('')||bos(k?'Bu listede görev yok':'Bu listede kargo yok',k&&diger.length?'Atanan görevleri kontrol edin.':'Yeni kayıtlar burada görünecek.')}`;
}
function mesajlar(){
  return `<div class="satir arali"><h1>Bildirimler</h1><button class="metin oku" data-islem="oku">Tümünü oku</button></div>`+
    (veri.mesajlar.map(m=>`<button class="paket mesaj" ${m.no?'data-no="'+metin(m.no)+'"':''}><small>${m.okundu?'':'<i class="nokta"></i> '}${metin(m.zaman)}</small><p>${metin(m.metin)}</p></button>`).join('')||bos('Henüz bildirim yok','Kargo hareketleri burada görünecek.'));
}
function teslimAlani(){
  if(teslimTarama) return `<div class="okundu"><b>${simge('tik')} Teslimat QR kodu okundu</b>
    <button type="button" class="metin" data-sil="1">Kodu elle gir</button></div>`;
  return `<button class="tus ikincil" type="button" data-tara="1">${simge('tarama')} Teslimat QR kodunu tara</button>
    <label>Veya teslimat kodunu gir<input name="kod" inputmode="numeric" pattern="[0-9]{4}" maxlength="4" placeholder="4 haneli kod" required></label>`;
}
function islemler(k){
  if(!k.zimmet) return k.asama==='VARIS_SUBESINDE'?'<button class="tus" data-islem="zimmet">Zimmete al</button>':'<p class="alt">Paketin varış şubesine ulaşması bekleniyor.</p>';
  if(k.goz) return `<form class="kart" data-form="birak"><h3>${metin(k.sube)} · Göz ${k.goz}</h3>
    <button type="button" class="tus ikincil" data-tara="1">Paket etiketini tara</button>
    <label>Takip no<input name="etiket" required autocapitalize="characters"></label>
    <button class="tus">Dolaba yerleştir</button></form>`;
  if(k.sorun) return k.deneme<2?'<button class="tus" data-islem="tekrar">Yeniden dağıtıma çıkar</button>':'<p class="alt">Paketin şubeye dönmesi gerekiyor.</p>';
  return `<form class="kart" data-form="teslim"><h3>Teslimatı tamamla</h3>
    <label>Teslim alan<input name="alan" maxlength="100" value="${metin(k.ad)}" required></label>
    ${k.iade?'':teslimAlani()}
    <button class="tus">Teslimatı onayla ${simge('tik')}</button></form>
    <details class="kart"><summary>Teslim edilemedi</summary><form data-form="sorun">
    <label>Neden<textarea name="neden" minlength="5" maxlength="250" required></textarea></label>
    <button class="tus tehlike">Başarısız denemeyi kaydet</button></form></details>`;
}
function paketModeli(k,resim){
  const [en,boy,yuk]=k.olcu||[];
  const derinlik=en?Math.min(120,Math.max(60,140*boy/en)):92;
  const yukseklik=en?Math.min(140,Math.max(95,155*yuk/en)):120;
  const teslim=k.asama==='TESLIM_EDILDI';
  return `<div class="model ${teslim?'teslim':''}" style="--derinlik:${derinlik}px;--yuk:${yukseklik}px">
    <div class="koli"><div class="on">${resim}</div><i class="arka"></i><i class="sol"></i><i class="sag"></i>
      ${teslim?'<i class="icPaket"></i>':''}<i class="kapak"></i><i class="kapak ikinci"></i>
    </div></div>
    <div class="duz" hidden>${resim}</div>
    <button class="metin etiketSec" type="button">Düz etiketi göster</button>`;
}
ana.addEventListener('pointerdown',e=>{
  const alan=e.target.closest('.model');
  if(!alan)return;
  alan.setPointerCapture(e.pointerId);
  const ilk=e.clientX,aci=Number(alan.dataset.aci||-22);
  alan.onpointermove=olay=>{
    alan.dataset.aci=aci+(olay.clientX-ilk)*.85;
    alan.style.setProperty('--aci',alan.dataset.aci+'deg');
  };
  alan.onlostpointercapture=()=>alan.onpointermove=null;
});
ana.addEventListener('click',e=>{
  const tus=e.target.closest('.etiketSec');
  if(!tus)return;
  const duz=tus.parentElement.querySelector('.duz');
  duz.hidden=!duz.hidden;
  tus.parentElement.querySelector('.model').hidden=!duz.hidden;
  tus.textContent=duz.hidden?'Düz etiketi göster':'3B pakete dön';
});
function qrKart(k){
  const paket=paketModeli(k,`<img draggable="false" alt="Paket etiketi ${metin(k.no)}" src="data:image/png;base64,${k.paketQr}">`);
  const kod=k.kod?`<div class="satir arali kodSatiri"><b>Teslimat kodu</b><b class="kod">${metin(k.kod)}</b></div><small>Yalnızca teslim alırken paylaşın.</small>`:'';
  if(!k.paketQr) return kod?`<section class="kart qr">${kod}</section>`:'';
  if(!k.teslimQr) return `<section class="kart qr"><h3>Paket etiketi</h3>${paket}${kod}</section>`;
  return `<section class="kart qr"><details>
    <summary class="satir arali"><b class="ac">Paket etiketi</b><b class="kapat">Teslimat QR kodu</b>
      <span class="satir">${simge('tarama')}<span class="ac">Teslimat kodu</span><span class="kapat">Pakete dön</span></span></summary>
    <img alt="Teslimat QR kodu" src="data:image/png;base64,${k.teslimQr}">
    ${kod}</details><div class="etiketResmi">${paket}</div></section>`;
}
function musteri(k){
  const sube=k.tercih==='SUBEDEN';
  return `${qrKart(k)}
    <div class="kart"><h3>${k.dolap?'Şube dolabı · '+(k.goz||''):sube?'Şubeden alım':'Adrese teslim'}</h3><p>${metin(k.sube)} şubesi</p>
    ${k.dolapSec?'<button class="tus" data-islem="dolap">Şube dolabına bırak</button>':''}
    ${k.hazir?`<form data-form="dolaptanAl"><label>Teslimat kodu<input required name="kod" inputmode="numeric" pattern="[0-9]{4}"></label><button class="tus">Dolabı aç ve teslim al</button></form>`:''}
    ${k.degisebilir?`<button class="tus ikincil" data-islem="${sube?'adres':'sube'}">${sube?'Adrese teslim istiyorum':'Şubeden alacağım'}</button>`:''}</div>
    ${k.puanVer?`<form data-form="puan" class="kart"><h3>Teslimatı değerlendir</h3><label>Puan (1–5)<input name="puan" type="number" min="1" max="5" required></label>
    <textarea aria-label="Değerlendirme yorumu" name="yorum" placeholder="Yorumunuz" maxlength="180"></textarea><button class="tus">Gönder</button></form>`:k.puan?'<p>Puanınız '+k.puan+'/5</p>':''}
    <h2>Kargo hareketleri</h2><section class="kart">${k.gecmis.map(h=>`<div class="adim"><h3>${metin(h.yer)}</h3><small>${metin(h.zaman)}</small><p>${metin(h.metin)}</p></div>`).join('')}</section>`;
}
function kaynak(k){
  if(!k?.hareket) return '';
  return `<div class="kaynak"><span class="etiket ${k.gps?'':'bekle'}">${simge(k.gps?'konum':'arac')}${k.gps?'Telefon GPS':'Simülasyon'}</span><small>${k.gps?'Planlanan rota · yaklaşık süre':'Örnek araç hareketi'}</small></div>`;
}
function yuk(k){
  const yer=veri.yuk?.find(y=>y.no===k.no);
  if(!yer) return '';
  const grup=Math.floor((yer.bolme-1)/6);
  const hucreler=veri.yuk.filter(y=>Math.floor((y.bolme-1)/6)===grup).map(y=>
    `<button data-no="${metin(y.no)}" aria-label="${metin(y.no)}" class="${y===yer?'isaret':''}" style="grid-area:${y.ust?1:2}/${6-(y.bolme-1)%6}">${y.bolme}</button>`).join('');
  return `<section class="kart"><div class="satir arali"><b>Araç içi</b><small>%${veri.doluluk} dolu</small></div>
    <div class="yukPlani">${hucreler}</div><div class="satir arali"><strong>${metin(yer.yer)}</strong><small>Kapı →</small></div></section>`;
}
function detay(k){
  if(!k&&veri.kurye) return '<p>Görev yükleniyor…</p>';
  if(!k) return `<form class="kart" data-form="takip"><h3>Kargo takibi</h3><label>Takip numarası<input name="no" value="${metin(no)}" placeholder="TK-1001" required></label>
    <label>Takip doğrulama kodu<input name="kod" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" placeholder="6 haneli kod" required></label>
    <p>Kodunuzu bildirimlerinizde bulabilirsiniz.</p><button class="tus">Kargoyu göster</button>
    <button type="button" class="tus ikincil" data-sayfa="mesajlar">Bildirimlerim</button></form>`;
  return `<div class="satir arali"><h1>${metin(k.no)}</h1><span class="etiket">${metin(k.durum)}</span></div>
    <p>${metin(k.icerik)} · ${k.kg} kg</p>
    <div id="harita"></div>
    ${kaynak(k)}
    ${k.kuryeAdi?`<p class="surucu">${simge('profil')} ${metin(k.kuryeAdi)} · ${metin(k.arac)}</p>`:''}
    ${sure(k)||'<p>'+metin(k.tahmin)+'</p>'}
    ${veri.kurye?yuk(k)+`<section class="kart"><h3>${metin(k.ad)}</h3><p>${metin(k.telefon)}</p><p>${metin(k.adres)}</p><div class="alt"><b>${k.tutar?'Tahsilat · '+k.tutar+' TL':'Tahsilat yok'}</b><p>${metin(k.bilgi)}</p></div></section>`+islemler(k):musteri(k)}`;
}
function icerik(k){
  if(sayfa==='iadeler'&&!veri.kurye)return iadeler();
  if(sayfa==='detay') return detay(k);
  if(sayfa==='mesajlar') return mesajlar();
  if(sayfa==='profil') return `<div class="satir arali"><h1>Hesabım</h1>${temaTusu}</div><section class="kart hesap">
    <div class="satir"><span class="kutu">${simge('profil')}</span><div class="buyut"><h3>${metin(veri.ad)}</h3><small>${veri.kurye?'Kurye':'Müşteri'}</small></div></div>
    <div class="alt satir">${simge(veri.kurye?'arac':'kutu')}<b>${veri.kurye?metin(veri.arac):veri.bakiye==null?'Bakiye alınamadı':veri.bakiye+' TL bakiye'}</b></div></section>
    <section class="kart"><h3>3D sunum</h3><button class="tus ikincil" data-sunum="1">${izleyici?'Sunumdan ayrıl':'Sunuma katıl'}</button></section>
    <div class="kart"><h3>Bağlantı</h3><p>${metin(ip)}</p><p>${veri.sunum?'Geçici sunum oturumu':'Ortak kayıt'}</p></div>${ios?'<button class="tus ikincil" data-unut="1">Biyometrik girişi sil</button>':''}<button class="tus tehlike" data-islem="cikis">Çıkış yap</button>`;
  if(sayfa==='rota'){
    const duraklar=veri.liste.filter(t=>t.zimmet);
    return '<h1>Teslimat rotası</h1>'+(duraklar.length?'<div id="harita"></div>'+kaynak(k)+'<article class="kart"><strong>Rota tahmini</strong><p>'+metin(veri.plan)+'</p><small>Kuş uçuşu mesafe · 20 km/sa + durak başına 3 dk</small></article>'+gpsKart()+duraklar.map(kart).join(''):bos('Henüz durak yok','Atanan bir paketi zimmetinize alın.'));
  }
  return anaSayfa();
}
function goster(basa){
  const kurye=veri.kurye;
  const saat=veri.saat??new Date().getHours();
  const gece=saat<6||saat>=21;
  document.body.className=gece||kurye?'gece':'';
  document.body.dataset.vakit=gece?'gece':saat<11?'sabah':saat<17?'ogle':'aksam';

  const k=veri.detay?.no===no?veri.detay:null;
  const durum=cevrimdisi?'Bağlantı yok':veri.sunum?'Sunum':'Bağlı';
  const ust=sayfa==='ana'?marka:'<button class="satir" data-sayfa="ana">'+simge('geri')+(kurye?'Görevler':'Kargolarım')+'</button>';
  const html=`<header>${ust}<div class="satir"><span class="baglanti ${cevrimdisi?'kesik':''}">${durum}</span><button class="yuvarlak" aria-label="Yenile" data-islem="panel">${simge('yenile')}</button></div></header>
    <div class="offline" hidden>Bağlantı kesildi. Son bilgiler gösteriliyor.</div>`+(izleyici && veri.ornekTur?`<section class="kart"><strong>Sunum · Kurye kapıda</strong>${kurye&&!web?'<button class="tus" data-tara="1">Örnek QR tara</button>':''}</section>`:'')+kuyruk.map(t=>`<section class="kart"><b>${metin(t.no)} · Onay bekliyor</b><button class="metin" data-vazgec="${metin(t.no)}">Sıradan çıkar</button></section>`).join('')+icerik(k);
  if(html!==sonIcerik){
    const odak=document.activeElement;
    const ayniDurum=k && k.asama===harita?.k?.asama && k.sorun===harita?.k?.sorun;
    if(!basa && odak?.matches('input,textarea,select') && (ayniDurum || sayfa==='iadeler') && !teslimTarama) return;
    const onceki=ana.querySelector('#harita');
    const eskiKutu=ana.querySelector('.model');
    const alanlar = [...ana.querySelectorAll('form [name]')];
    const acik = ana.querySelector('details')?.open;
    ana.innerHTML=html;
    sonIcerik=html;
    if(!basa && ayniDurum && eskiKutu && k.no===harita?.k?.no && ana.querySelector('.model')){
      ana.querySelector('.model').replaceWith(eskiKutu);
      if(eskiKutu.hidden)ana.querySelector('.etiketSec').click();
    }
    if(!basa){
      for(const alan of alanlar){
        const siparis=alan.form?.dataset.siparis;
        const hedef=siparis?ana.querySelector('form[data-siparis="'+CSS.escape(siparis)+'"]'):ana;
        const yeni=hedef?.querySelector('[name="'+alan.name+'"]');
        if(yeni && (yeni.tagName!=='SELECT'||[...yeni.options].some(o=>o.value===alan.value))) yeni.value=alan.value;
      }
      if(acik&&ana.querySelector('details')) ana.querySelector('details').open=true;
    }
    if(onceki&&!basa&&ana.querySelector('#harita')) ana.querySelector('#harita').replaceWith(onceki);
    else harita=null;
  }
  ana.querySelector('.offline').hidden=!cevrimdisi;
  const sayi=veri.mesajlar?.filter(m=>!m.okundu).length;
  menu.innerHTML=sekme('ana','kutu',kurye?'Görevler':'Kargolarım')+
    (kurye?sekme('rota','rota','Rotam'):sekme('detay','rota','Takip')+sekme('mesajlar','bildirim','Bildirimler',sayi))+
    sekme('profil','profil','Hesabım');
  const alan=ana.querySelector('#harita');
  if(alan&&k){
    const duraklar=kurye?veri.liste.filter(t=>t.zimmet):[];
    const noktalar=[k.konum,...duraklar.map(d=>d.hedef)];
    if(k.hedef) noktalar.push(k.hedef);
    if(k.yol) noktalar.push(...k.yol);
    if(!harita || !!harita.k?.gps!==!!k.gps || harita.k?.no!==k.no || !!harita.k?.hareket!==!!k.hareket || (!harita.k?.yol && k.yol))
      harita=new Harita(alan,noktalar);
    harita.guncelle(k,duraklar);
  }
  if(basa) {
    window.scrollTo(0,0);
    if(!matchMedia('(prefers-reduced-motion: reduce)').matches)
      ana.animate([{opacity:.6,transform:'translateY(8px)'},{opacity:1,transform:'none'}],180);
  }
}
document.addEventListener('click',e=>{
  const qr=e.target.closest('.qr summary');
  if(qr) requestAnimationFrame(()=>qr.closest('.qr')?.scrollIntoView({block:'center'}));
  const tus=e.target.closest('button');
  if(!tus) return;
  if(tus.dataset.tema)return temaPenceresi.showModal();
  if(tus.closest('dialog')) return;
  if(bekleyen==='panel') {
    sirada=()=>tus.click();
    return;
  }
  if(bekleyen) return;
  const d=tus.dataset;
  if(d.sunum){izleyici=!izleyici;goster(false);return}
  if(d.yuz){bekleyen='giris';ios.postMessage({islem:'biyometri'});return}
  if(d.unut)return onayla('Biyometrik girişi sil','Bu cihazdaki kayıtlı giriş bilgileri silinecek.','Kaydı sil',()=>ios.postMessage({islem:'unut'}),true,'');
  if(d.vazgec)return onayla('Bekleyen işlemi kaldır','Bu işlem yeniden gönderilmeyecek.','Sıradan çıkar',()=>{
    kuyruk=kuyruk.filter(t=>t.no!==d.vazgec);sakla();goster(false);
    return bildir('Yeniden gönderilmeyecek. Sunucudaki durumu kontrol edin.');
  },true,d.vazgec);
  if(d.gps) gpsSec(d.gps==='ac');
  if(d.tara) tara(d.alim);
  if(d.sil){teslimTarama='';goster(false)}
  if(d.no) detayAc(d.no);
  if(d.sayfa==='rota'){
    const ilk=veri.liste.find(k=>k.zimmet);
    sayfa='rota'; no=ilk?.no||''; goster(true); iste('panel');
  } else if(d.sayfa) gezin(d.sayfa);
  if(d.islem) islemYap(d.islem);
  if(d.filtre!=null){filtre=Number(d.filtre);goster(true)}
});
document.addEventListener('submit',e=>{
  e.preventDefault();
  if(onay.open || (bekleyen&&bekleyen!=='panel')) return;
  const form=Object.fromEntries(new FormData(e.target));
  const islem=e.target.dataset.form;
  if(islem==='paket') return qrOkundu(form.paketNo.trim());
  if(islem==='iadeIste'){
    form.no=e.target.dataset.siparis;
    const secim=veri.secenekler.find(o=>o.siparis===form.no && o.secim===form.secim);
    if(!secim)return bildir('Bu ürün artık iadeye uygun değil.');
    return onayla('Evden iade talebi',secim.urun+' · '+secim.tutar+' TL\n'+secim.adres+'\nTutar, mağazaya teslimden sonra cüzdanınıza yatırılacak.',
      'Talep oluştur',()=>iste('iadeIste',form),false,form.no);
  }
  if(islem==='teslim' && teslimTarama) form.kod=teslimTarama;
  if(islem==='giris'){
    ip=web?location.hostname:form.ip.trim().toLowerCase();
    const kod=form.kod.toLowerCase().replace(/[ -]/g,'');
    if(!adresGecerli(ip)||!/^[0-9a-f]{24}$/.test(kod)){
      if(!web) e.target.querySelector('details').open=true;
      return bildir('QR kodu tarayın veya adres ve 24 karakterli kodu girin.');
    }
    iz=kod.slice(0,16);
    delete form.ip; delete form.kod;
    form.eslesme=web||bulutAdresi(ip)?kod:kod.slice(16);
  }
  islemYap(islem,form);
});
setInterval(()=>{
  if(!oturum||document.hidden||bekleyen||onay.open) return;
  if(sayfa==='rota') no=veri.liste.find(k=>k.zimmet)?.no||'';
  iste('panel');
},2500);
document.addEventListener('visibilitychange',()=>{
  if(document.hidden && kamera.open)kamera.close();
  if(document.hidden && paylasim) gpsSec(false);
  if(oturum&&!document.hidden) iste('panel');
});
giris();
