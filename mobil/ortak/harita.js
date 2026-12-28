// Masaüstündeki yol ve araç noktaları 0–1 aralığındaki Mercator koordinatlarıdır.
class Harita {
  constructor(alan, noktalar) {
    this.alan = alan;
    alan.innerHTML = '<div class="katman"></div><svg class="yol"></svg><div class="pinler"></div>' +
      '<div class="kontrol"><button aria-label="Yakınlaştır">+</button><button aria-label="Uzaklaştır">−</button><button aria-label="Rotayı sığdır">◎</button></div>' +
      '<span class="telif">© OpenStreetMap contributors</span><span class="eksik" hidden>Harita yüklenemedi</span>';
    this.resimler = new Map();
    this.noktalar = noktalar;
    this.sigdir();
    alan.querySelectorAll('.kontrol button').forEach((b,i) => b.onclick = () => {
      this.elle=true;
      if (i === 2) this.sigdir();
      else this.z = Math.min(18, Math.max(4, this.z + (i === 0 ? 1 : -1)));
      this.ciz();
    });
    alan.onpointerdown = e => {
      if (e.target.closest('button')) return;
      alan.setPointerCapture(e.pointerId);
      this.bas = [e.clientX, e.clientY, this.x, this.y];
    };
    alan.onpointermove = e => {
      if (!this.bas) return;
      this.elle=true;
      this.x = this.bas[2] + (this.bas[0]-e.clientX)/this.olcek;
      this.y = this.bas[3] + (this.bas[1]-e.clientY)/this.olcek;
      this.ciz();
    };
    alan.onpointerup = alan.onpointercancel = () => this.bas = null;
  }
  sigdir() {
    const x = this.noktalar.map(p=>p[0]), y = this.noktalar.map(p=>p[1]);
    const sol = Math.min(...x), sag = Math.max(...x), ust = Math.min(...y), alt = Math.max(...y);
    this.x = (sol+sag)/2;
    this.y = (ust+alt)/2;
    this.z = 16;
    while (this.z>4 && ((sag-sol)*256*2**this.z>this.alan.clientWidth-110 || (alt-ust)*256*2**this.z>166)) this.z--;
  }
  guncelle(k, duraklar) {
    if(this.k && k.hareket){
      const dx=k.konum[0]-this.k.konum[0],dy=k.konum[1]-this.k.konum[1];
      if(dx||dy)this.aci=Math.atan2(dy,dx);
    }
    if(!this.elle && !duraklar.length && k.hedef && k.onceki===0 && k.dakika!=null && k.dakika<=3){
      this.x=k.konum[0];this.y=k.konum[1];this.z=16;
    }
    this.k = k;
    this.duraklar = duraklar;
    this.ciz();
  }
  ciz() {
    const a = this.alan, n = 2**this.z;
    this.olcek = 256*n;
    const sol = this.x*this.olcek-a.clientWidth/2, ust = this.y*this.olcek-a.clientHeight/2;
    const ekran = p => [p[0]*this.olcek-sol, p[1]*this.olcek-ust];
    const gorunen = new Set();
    for(let x=Math.floor(sol/256);x*256<sol+a.clientWidth;x++) {
      for(let y=Math.floor(ust/256);y*256<ust+a.clientHeight;y++) {
        if(x<0||x>=n||y<0||y>=n) continue;
        const id = this.z+'/'+x+'/'+y;
        gorunen.add(id);
        if(!this.resimler.has(id)) {
          const img = new Image(256,256);
          img.onerror = () => a.querySelector('.eksik').hidden=false;
          img.onload = () => a.querySelector('.eksik').hidden=true;
          img.src = 'https://tile.openstreetmap.org/'+id+'.png';
          a.querySelector('.katman').append(img);
          this.resimler.set(id,img);
        }
        this.resimler.get(id).style.transform = 'translate('+(x*256-sol)+'px,'+(y*256-ust)+'px)';
      }
    }
    for (const [id,img] of this.resimler) if(!gorunen.has(id)) {
      img.remove();
      this.resimler.delete(id);
    }
    const k=this.k;
    const yol=(k.yol||[]).map(p=>ekran(p).join(',')).join(' ');
    a.querySelector('.yol').innerHTML = yol ? '<polyline fill="none" stroke="white" stroke-width="7" points="'+yol+'"/><polyline stroke-linejoin="round" fill="none" stroke="#006c63" stroke-width="4" points="'+yol+'"/>' : '';
    const pinler=a.querySelector('.pinler');
    pinler.replaceChildren();
    function pin(p,icerik,tur,tikla) {
      const [x,y]=ekran(p), tus=document.createElement(tikla?'button':'span');
      tus.className='pin '+tur;
      tus.style.left=x+'px';
      tus.style.top=y+'px';
      tus.innerHTML=icerik;
      if(tikla) tus.onclick=tikla;
      pinler.append(tus);
    }
    if(this.duraklar.length) {
      for(const d of this.duraklar) pin(d.hedef,d.sira||'!','',()=>detayAc(d.no));
    } else if(k.hedef) pin(k.hedef,simge('ev'),'');
    pin(k.konum,simge(k.hareket?'arac':'kutu'),'arac');
    if(this.aci)pinler.lastChild.querySelector('svg').style.transform='rotate('+this.aci+'rad)';
  }
}
