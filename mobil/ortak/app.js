'use strict';
const ana = document.querySelector('main'), menu = document.querySelector('nav');
let ip='', iz='', oturum='', veri=null, sayfa='ana', no='', filtre=0;
let sirada=null, bekleyen=null, harita=null, zaman, sonIcerik='', cevrimdisi=false;
const ikonlar={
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
const marka='<div class="marka"><span class="kutu">'+simge('kutu')+'</span>TK Kargo</div>';
const resim=`<svg class="resim" viewBox="0 0 190 160" aria-hidden="true">
<circle cx="115" cy="80" r="77" fill="#ffffff" opacity=".055"/><circle cx="115" cy="80" r="62" fill="#ffffff" opacity=".07"/>
<path d="M1 112C30 144 64 64 121 105S181 134 168 66Q165 45 136 40" stroke="#baf2dc" stroke-width="2" stroke-dasharray="5 6" fill="none"/>
<path d="M137 13a15 15 0 0 0-15 15q0 11 15 28q15-17 15-28a15 15 0 0 0-15-15" fill="#ffbc72"/><circle cx="137" cy="28" r="6" fill="#006c63"/>
<path d="M35 108 89 83 163 114 110 141Z" fill="#073435" opacity=".6"/>
<path d="M37 61 82 42 128 60 84 80Z" fill="#ffe0ae"/><path d="M37 61 84 80V120L37 101Z" fill="#ffbc72"/>
<path d="M84 80 128 60V100L84 120Z" fill="#dc844c"/><path d="M56 53 66 49 113 67 103 72V87L113 82V67" fill="#fff8dd"/>
<path d="M44 85 63 93V104L44 96Z" fill="white"/><path d="M47 89 59 94M47 92 55 95" stroke="#ad7848" stroke-width="1.4"/>
<path d="M95 100 123 88 150 99 122 112Z" fill="#e6fff2"/><path d="M95 100 122 112V136L95 124Z" fill="#a0ebd1"/>
<path d="M122 112 150 99V123L122 136Z" fill="#48b99c"/><path d="M105 96 112 93 139 104 132 108V116L139 113V104" fill="#fff"/></svg>`;
function bildir(mesaj){
  const alan=document.querySelector('#uyari');
  alan.textContent=mesaj;
  alan.hidden=false;
  clearTimeout(zaman);
  zaman=setTimeout(()=>alan.hidden=true,3800);
}
function giris(){
  oturum=''; veri=null; no=''; filtre=0; sayfa='ana'; harita=null; sonIcerik='';
  document.body.className='giris';
  menu.replaceChildren();
  ana.innerHTML=`<header>${marka}<span class="etiket">Mobil</span></header>
  <section class="hero">${resim}<div class="baslik">TK KARGO</div><h1>Hoş geldiniz</h1><p>Gönderilerinizi ve teslimatlarınızı takip edin.</p></section>
  <form class="kart" data-form="giris">
  <label>Bilgisayar adresi<input name="ip" autocapitalize="none" spellcheck="false" placeholder="192.168.1.10" required value="${metin(ip)}"></label>
  <label>Eşleştirme kodu<input name="kod" autocomplete="off" autocapitalize="none" spellcheck="false" placeholder="Masaüstündeki bağlantı kodu" required></label>
  <small>Aynı Wi-Fi ağına bağlanın. Masaüstü giriş ekranından “Telefon bağla”yı seçin.</small>
  <div class="alt"></div>
  <label>Kullanıcı adı<input name="ad" autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="Müşteri veya kurye" required></label>
  <label>Parola<input type="password" name="parola" autocomplete="current-password" placeholder="Parolanız" required></label>
  <button class="tus">Giriş yap ${simge('ileri')}</button></form>`;
  window.scrollTo(0,0);
}

function iste(islem, alanlar={}){
  if(bekleyen==='panel' && islem!=='panel') {
    sirada=()=>iste(islem,alanlar);
    return;
  }
  if(bekleyen) return;
  bekleyen=islem;
  if(islem!=='panel') document.querySelectorAll('.tus').forEach(b=>b.disabled=true);
  const form=new URLSearchParams({islem,oturum,no,...alanlar}).toString();
  if(window.Android) Android.gonder(ip,iz,form);
  else if(window.webkit?.messageHandlers?.telefon) webkit.messageHandlers.telefon.postMessage({ip,iz,form});
  else yanit('');
}

function yanit(cevap){
  const islem=bekleyen;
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
    giris();
    if(islem!=='cikis') bildir('Oturum kapandı. Tekrar giriş yapın.');
    return;
  }
  if(!sonuc){
    cevrimdisi=true;
    if(veri) document.querySelector('.offline').hidden=false;
    if(islem!=='panel') bildir('Bağlanılamadı. Wi-Fi, adres ve eşleştirme kodunu kontrol edin.');
    return;
  }
  cevrimdisi=false;
  if(sonuc.hata){bildir(sonuc.hata);return}
  if(sayfa==='rota'&&!sonuc.detay) no='';
  if(sonuc.oturum) oturum=sonuc.oturum;
  const eski=veri;
  veri=sonuc;
  if(eski?.mesajlar && veri.mesajlar?.length>eski.mesajlar.length) bildir(veri.mesajlar[0].metin);
  const mesajlar={zimmet:'Paket zimmetinize alındı.',teslim:'Teslimat tamamlandı.',sorun:'Teslimat denemesi kaydedildi.',tekrar:'Yeniden dağıtıma çıktı.',puan:'Değerlendirmeniz kaydedildi.',sube:'Şubeden teslim seçildi.',adres:'Adrese teslim seçildi.'};
  if(mesajlar[islem]){
    bildir(sonuc.uyari||mesajlar[islem]);
    sayfa='ana'; no=''; filtre=0;
  }
  if(islem==='takip'){no=veri.detay.no;sayfa='detay'}
  if(sayfa==='detay'&&!veri.detay&&veri.kurye){
    sayfa='ana';no='';bildir('Görev listesi değişti.');
  }
  if(sonuc.uyari) bildir(sonuc.uyari);
  goster(islem!=='panel');
}

function gezin(hedef){
  if(bekleyen==='panel') {sirada=()=>gezin(hedef);return}
  if(bekleyen) return;
  sayfa=hedef; no=''; filtre=0;
  goster(true);
  iste('panel');
}
function geri(){
  if(!oturum||sayfa==='ana') return false;
  gezin('ana');
  return true;
}
function detayAc(numara){
  if(bekleyen==='panel') {sirada=()=>detayAc(numara);return}
  if(bekleyen) return;
  no=numara; sayfa='detay'; goster(true); iste('panel');
}
function sekme(ad,ikon,yazi){
  const secili=sayfa===ad||ad==='ana'&&sayfa==='detay';
  return `<button class="${secili?'secili':''}" data-sayfa="${ad}"><span>${simge(ikon)}</span>${yazi}</button>`;
}
function bos(baslik,aciklama){
  return `<section class="kart bos"><span class="kutu">${simge('kutu')}</span><h3>${baslik}</h3><p>${aciklama}</p></section>`;
}
function sure(k){
  if(k.onceki==null) return '';
  const sira=k.onceki===0?'Sıradaki':k.onceki+' teslimat';
  const zaman=k.dakika==null?'Beklemede':k.dakika===0?'Onay bekliyor':k.dakika+' dk';
  return `<div class="ozet"><div><strong>${sira}</strong><small>${k.onceki===0?'İlk durak':veri.kurye?'Önceki duraklar':'Önünüzde'}</small></div><div><strong>${zaman}</strong><small>Tahmini varış</small></div></div>`;
}
function kart(k){
  const kurye=veri.kurye;
  const etiket=k.sorun?'Teslim edilemedi':k.sira?k.sira+'. durak':k.durum;
  return `<button class="paket" data-no="${metin(k.no)}">
    <div class="satir arali"><b>${metin(k.no)}</b><span class="etiket ${k.kapali?'kapali':k.sorun?'bekle':''}">${metin(etiket)}</span></div>
    <div class="satir alt"><span class="kutu">${simge(k.kapali?'tik':k.hareket||k.zimmet?'arac':'kutu')}</span>
    <div class="buyut"><h3>${metin(kurye?k.ad:k.icerik)}</h3><p>${metin(kurye?k.adres:(k.alici?'Gelen':'Giden')+' · '+k.sube)}</p></div>${simge('ileri')}</div>
    ${!kurye&&k.onceki!=null?'<div class="alt">'+sure(k)+'</div>':''}
    ${kurye&&!k.zimmet&&k.asama==='VARIS_SUBESINDE'?'<div class="alt metin">Zimmete hazır</div>':''}</button>`;
}
function anaSayfa(){
  const k=veri.kurye, liste=veri.liste;
  const acik=liste.filter(t=>k?t.zimmet:!t.kapali);
  const diger=liste.filter(t=>!acik.includes(t));
  const gosterilen=filtre===0?acik:diger;
  return `<section class="hero">${resim}<div class="baslik">${k?'KURYE PANELİ':'MÜŞTERİ PANELİ'}</div>
    <h1>Merhaba, ${metin(veri.ad.split(' ')[0])}</h1>
    <div class="sayilar"><div><div class="sayi">${acik.length}</div><small>${k?'Zimmetimde':'Aktif kargo'}</small></div>
    <div><div class="sayi">${diger.length}</div><small>${k?'Atanan':'Geçmiş'}</small></div></div></section>
    <div class="secimler"><button class="${filtre===0?'secili':''}" data-filtre="0">${k?'Zimmetimde':'Aktif kargolar'}</button>
    <button class="${filtre===1?'secili':''}" data-filtre="1">${k?'Atanan görevler':'Geçmiş'}</button></div>
    ${gosterilen.map(kart).join('')||bos(k?'Bu listede görev yok':'Bu listede kargo yok',k&&diger.length?'Atanan görevleri kontrol edin.':'Yeni kayıtlar burada görünecek.')}`;
}
function mesajlar(){
  return `<div class="satir arali"><h2>Bildirimler</h2><button class="metin" data-islem="oku">Tümünü oku</button></div>`+
    (veri.mesajlar.map(m=>`<button class="paket" ${m.no?'data-no="'+metin(m.no)+'"':''}><small>${m.okundu?'':'🟢 '}${metin(m.zaman)}</small><p>${metin(m.metin)}</p></button>`).join('')||bos('Henüz bildirim yok','Kargo hareketleri burada görünecek.'));
}
function islemler(k){
  if(!k.zimmet) return k.asama==='VARIS_SUBESINDE'?'<button class="tus" data-islem="zimmet">Zimmete al</button>':'<p class="alt">Paketin varış şubesine ulaşması bekleniyor.</p>';
  if(k.sorun) return k.deneme<2?'<button class="tus" data-islem="tekrar">Yeniden dağıtıma çıkar</button>':'<p class="alt">Paketin şubeye dönmesi gerekiyor.</p>';
  return `<form class="kart" data-form="teslim"><h3>Teslimatı tamamla</h3>
    <label>Teslim alan<input name="alan" maxlength="100" value="${metin(k.ad)}" required></label>
    ${k.iade?'':'<label>Teslimat kodu<input name="kod" inputmode="numeric" pattern="[0-9]{4}" maxlength="4" placeholder="4 haneli kod" required></label>'}
    <button class="tus">Teslim et ${simge('tik')}</button></form>
    <details class="kart"><summary>Teslim edilemedi</summary><form data-form="sorun">
    <label>Neden<textarea name="neden" minlength="5" maxlength="250" required></textarea></label>
    <button class="tus tehlike">Başarısız denemeyi kaydet</button></form></details>`;
}
function musteri(k){
  const sube=k.tercih==='SUBEDEN';
  return `${k.kod?`<div class="kart satir arali"><div><h3>Teslimat kodu</h3><small>Yalnızca teslim alırken paylaşın.</small></div><b class="kod">${metin(k.kod)}</b></div>`:''}
    <div class="kart"><h3>${sube?'Şubeden alım':'Adrese teslim'}</h3><p>${metin(k.sube)} şubesi</p>
    ${k.degisebilir?`<button class="tus ikincil" data-islem="${sube?'adres':'sube'}">${sube?'Adrese teslim istiyorum':'Şubeden alacağım'}</button>`:''}</div>
    ${k.puanVer?`<form data-form="puan" class="kart"><h3>Teslimatı değerlendir</h3><label>Puan (1–5)<input name="puan" type="number" min="1" max="5" required></label>
    <textarea name="yorum" placeholder="Yorumunuz" maxlength="180"></textarea><button class="tus">Gönder</button></form>`:k.puan?'<p>Puanınız '+k.puan+'/5</p>':''}
    <h2>Kargo hareketleri</h2><section class="kart">${k.gecmis.map(h=>`<div class="adim"><h3>${metin(h.yer)}</h3><small>${metin(h.zaman)}</small><p>${metin(h.metin)}</p></div>`).join('')}</section>`;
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
    ${sure(k)||'<p>'+metin(k.tahmin)+'</p>'}
    ${veri.kurye?`<section class="kart"><h3>${metin(k.ad)}</h3><p>${metin(k.telefon)}</p><p>${metin(k.adres)}</p><div class="alt"><b>Tahsilat · ${k.tutar} TL</b><p>${metin(k.bilgi)}</p></div></section>`+islemler(k):musteri(k)}`;
}
function icerik(k){
  if(sayfa==='detay') return detay(k);
  if(sayfa==='mesajlar') return mesajlar();
  if(sayfa==='profil') return `<h1>Hesabım</h1><div class="kart"><h3>${metin(veri.ad)}</h3><p>${veri.kurye?metin(veri.arac):'Müşteri · '+veri.bakiye+' TL bakiye'}</p>
    <p class="alt">Bağlı masaüstü · ${metin(ip)}</p><p>${veri.sunum?'Geçici sunum oturumu':'Ortak kayıt'}</p></div><button class="tus tehlike" data-islem="cikis">Çıkış yap</button>`;
  if(sayfa==='rota'){
    const duraklar=veri.liste.filter(t=>t.zimmet);
    return '<h1>Teslimat rotası</h1>'+(duraklar.length?'<div id="harita"></div>'+duraklar.map(kart).join(''):bos('Henüz durak yok','Atanan bir paketi zimmetinize alın.'));
  }
  return anaSayfa();
}
function goster(basa){
  document.body.className='';
  const kurye=veri.kurye;
  const k=veri.detay?.no===no?veri.detay:null;
  const durum=veri.sunum?'Sunum':'Bağlı';
  const ust=sayfa==='ana'?marka:'<button class="satir" data-sayfa="ana">'+simge('geri')+(kurye?'Görevler':'Kargolarım')+'</button>';
  const html=`<header>${ust}<div class="satir"><span class="etiket">${durum}</span><button class="yuvarlak" aria-label="Yenile" data-islem="panel">${simge('yenile')}</button></div></header>
    <div class="offline" hidden>Bağlantı kesildi. Son bilgiler gösteriliyor.</div>`+icerik(k);
  if(html!==sonIcerik){
    const odak=document.activeElement;
    if(!basa && odak?.matches('input,textarea') && k) return;
    const onceki=ana.querySelector('#harita');
    const alanlar = [...ana.querySelectorAll('form [name]')];
    const acik = ana.querySelector('details')?.open;
    ana.innerHTML=html;
    sonIcerik=html;
    if(!basa){
      for(const alan of alanlar){
        const yeni=ana.querySelector('[name="'+alan.name+'"]');
        if(yeni) yeni.value=alan.value;
      }
      if(acik&&ana.querySelector('details')) ana.querySelector('details').open=true;
    }
    if(onceki&&!basa&&ana.querySelector('#harita')) ana.querySelector('#harita').replaceWith(onceki);
    else harita=null;
  }
  ana.querySelector('.offline').hidden=!cevrimdisi;
  const sayi=veri.mesajlar?.filter(m=>!m.okundu).length;
  menu.innerHTML=sekme('ana','kutu',kurye?'Görevler':'Kargolarım')+
    (kurye?sekme('rota','rota','Rotam'):sekme('detay','rota','Takip')+sekme('mesajlar','bildirim','Bildirimler'+(sayi?' ('+sayi+')':'')))+
    sekme('profil','profil','Hesabım');
  const alan=ana.querySelector('#harita');
  if(alan&&k){
    const duraklar=kurye?veri.liste.filter(t=>t.zimmet):[];
    const noktalar=[k.konum,...duraklar.map(d=>d.hedef)];
    if(k.hedef) noktalar.push(k.hedef);
    if(k.yol) noktalar.push(...k.yol);
    if(!harita || harita.k?.no!==k.no || !!harita.k?.hareket!==!!k.hareket || (!harita.k?.yol && k.yol))
      harita=new Harita(alan,noktalar);
    harita.guncelle(k,duraklar);
  }
  if(basa) window.scrollTo(0,0);
}
document.addEventListener('click',e=>{
  const tus=e.target.closest('button');
  if(!tus) return;
  if(bekleyen==='panel') {
    sirada=()=>tus.click();
    return;
  }
  if(bekleyen) return;
  const d=tus.dataset;
  if(d.no) detayAc(d.no);
  if(d.sayfa==='rota'){
    const ilk=veri.liste.find(k=>k.zimmet);
    sayfa='rota'; no=ilk?.no||''; goster(true); iste('panel');
  } else if(d.sayfa) gezin(d.sayfa);
  if(d.islem) iste(d.islem);
  if(d.filtre!=null){filtre=Number(d.filtre);goster(true)}
});
document.addEventListener('submit',e=>{
  e.preventDefault();
  if(bekleyen&&bekleyen!=='panel') return;
  const form=Object.fromEntries(new FormData(e.target));
  const islem=e.target.dataset.form;
  if(islem==='giris'){
    ip=form.ip.trim();
    const kod=form.kod.toLowerCase().replace(/[ -]/g,'');
    if(!/^\d{1,3}(\.\d{1,3}){3}$/.test(ip)||ip.split('.').some(x=>Number(x)>255)) return bildir('Bilgisayarın IPv4 adresini girin.');
    if(!/^[0-9a-f]{24}$/.test(kod)) return bildir('Masaüstündeki 24 karakterli kodu girin.');
    iz=kod.slice(0,16);
    delete form.ip; delete form.kod;
    form.eslesme=kod.slice(16);
  }
  iste(islem,form);
});
setInterval(()=>{
  if(!oturum||document.hidden||bekleyen) return;
  if(sayfa==='rota') no=veri.liste.find(k=>k.zimmet)?.no||'';
  iste('panel');
},2500);
document.addEventListener('visibilitychange',()=>{if(oturum&&!document.hidden) iste('panel')});
giris();
