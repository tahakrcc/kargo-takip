import java.util.Map;

final class DepoSahnesi {
    final Cizim3D c = new Cizim3D();
    private final DepoModelleri m = new DepoModelleri(c);
    private static final int ZEMIN=0xc4d4df, KOYU=0x203e58, MAVI=0x306a98, SARI=0xffbb35,
        TURUNCU=0xff762a, BEYAZ=0xf8ffff, LAMBA=0xffacfcff;
    private static final double HAT=.47, RAF=-4.54;
    private static final int SUTUN=8, GOZ=24;
    private double t;
    private Kargo kargo;
    private double rx,ry;
    double x,y,z;
    boolean isaret, yogunluk;

    private double ara(double bas,double son) {
        double u=Math.clamp((t-bas)/(son-bas),0,1);
        return u*u*(3-2*u);
    }

    private void paket(double a,double b,double d) {
        x=a; y=b+.87; z=d;
        m.koli(kargo,a,b,d,.86,0,true);
    }

    static int goz(String raf) {
        if(raf==null || !raf.matches("[A-Z]-[0-9]{2}")) return 0;
        return (raf.charAt(0)-'A')*10+Integer.parseInt(raf.substring(2))-1;
    }

    private double rafX(int i) { return -4.52+(i%SUTUN)*1.19; }
    private double rafY(int i) { return .27+(i%GOZ/SUTUN)*1.12; }

    private void raflar(Map<String,Kargo> stok,int ilk) {
        m.golge(-.36,RAF,9.88,1.55);
        for(int j=0;j<3;j++) {
            double h=rafY(j*SUTUN);
            c.kutu(-.36,h-.12,RAF,9.65,.12,1.15,TURUNCU);
            c.kutu(-.36,h-.06,RAF-.41,9.56,.05,.27,0xb7875a);
        }
        for(int i=0;i<=SUTUN;i++)for(double d:new double[]{-.55,.55})
            c.kutu(rafX(0)-.6+1.19*i,0,RAF+d,.1,3.72,.09,MAVI);
        c.kutu(-.36,3.55,RAF,9.73,.14,1.24,MAVI);
        if(yogunluk){
            int[] adet=new int[SUTUN];
            for(var kod:stok.keySet()){
                int i=goz(kod)-ilk;
                if(i>=0 && i<GOZ) adet[i%SUTUN]++;
            }
            int[] renk={0xff32d7b2,0xfff6d152,0xfffa902a,0xffff515f};
            for(int i=0;i<SUTUN;i++){
                c.kutu(rafX(i),3.7,RAF,1.12,.26,1.16,renk[adet[i]]);
                c.kutu(rafX(i),.03,RAF+.82,1.11,.03,.41,renk[adet[i]]);
                m.yazi(adet[i]+"/3",rafX(i),3.82,RAF+.59,.58,.24,KOYU);
            }
        }
        for(var kayit:stok.entrySet()) {
            int i=goz(kayit.getKey());
            if(i<ilk || i>=ilk+GOZ || kayit.getValue()==kargo)continue;
            m.koli(kayit.getValue(),rafX(i),rafY(i),RAF,.86,0,true);
        }
    }

    private void agac(double a,double d) {
        m.golge(a,d,.89,.8);
        c.kutu(a,.03,d,.78,.37,.78,BEYAZ);
        c.kutu(a,.37,d,.16,.83,.16,0x835438);
        c.kutu(a,.99,d,.92,.72,.86,0x137761);
        c.kutu(a,1.66,d,.7,.48,.73,0x1ea47b);
        c.kutu(a,2.11,d,.42,.28,.4,0x50c992);
    }

    private void bina(boolean gece,double kapi) {
        c.kutu(0,-.8,0,20.45,.74,12.45,0x122c43);
        c.kutu(0,-.38,0,20.43,.14,12.43,0xfffb8530);
        c.kutu(0,-.24,0,20.46,.24,12.46,ZEMIN);
        for(int i=-9;i<=9;i+=2)c.kutu(i,.001,-1,.022,.002,9,0xa5b8ca);
        for(int i=-5;i<=3;i+=2)c.kutu(0,.001,i,20,.002,.022,0xa5b8ca);
        c.kutu(0,0,-5.96,20.2,4.78,.25,KOYU);
        c.kutu(0,4.76,-5.93,20.24,.16,.34,0x617e97);
        for(int i=-9;i<=9;i+=2) {
            c.kutu(i,.09,-5.79,1.92,4.48,.12,0x375879);
            c.kutu(i,3.84,-5.68,1.74,.72,.08,gece?0xff439fba:0x96e0ef);
            c.kutu(i,3.81,-5.62,.059,.8,.06,KOYU);
            c.kutu(i,3.59,-5.54,1.53,.058,.09,LAMBA);
        }
        c.kutu(-7.45,0,-4.39,4.03,3.13,2.47,BEYAZ);
        agac(-9.54,-1.87);
        agac(9.36,-4.55);
        c.kutu(-7.45,3.12,-4.39,4.22,.15,2.66,TURUNCU);
        for(int i=0;i<2;i++) {
            c.kutu(-8.77+i*.9,3.28,-4.73,.76,.27,.83,DepoModelleri.CELIK);
            for(int j=0;j<5;j++)c.kutu(-9.03+i*.9+j*.13,3.55,-4.73,.062,.01,.6,KOYU);
        }
        c.kutu(-7.45,1.04,-3.13,3.95,1.06,.08,DepoModelleri.CAM);
        for(int i=0;i<5;i++)c.kutu(-9.39+i*.97,1,-3.04,.07,1.16,.08,KOYU);
        c.kutu(-7.47,.22,-3.08,3.64,.52,.1,TURUNCU);
        m.yazi("01  •  KABUL",-7.45,.49,-3.01,2.22,.49,BEYAZ);
        c.kutu(-7.43,2.11,-3.12,3.97,.91,.09,KOYU);
        m.yazi("TK Kargo",-7.45,2.54,-3.05,3,.78,BEYAZ);
        c.kutu(7.14,0,-5.42,5.03,3.54,.47,0x426883);
        for(int i=0;i<10;i++) c.kutu(7.1,.08+.274*i,-5.16,3.86,.255,.12,0xaac0cf);
        c.kutu(7.11,2.89,-5.12,3.97,.58,.17,TURUNCU);
        m.yazi("02   •   SEVK",7.1,3.18,-5,2.45,.53,BEYAZ);
        for(double d:new double[]{-1.35,2.29}){
            c.kutu(9.44,0,d,.43,3.86,.36,KOYU);
            for(int j=0;j<5;j++)c.kutu(9.44,.3*j,d,.47,.14,.39,SARI);
            c.kutu(9.44,3.88,d,.29,.16,.28,kapi>.8?DepoModelleri.TURKUAZ:0xffff7863);
        }
        c.kutu(9.44,3.32,HAT,.5,.55,4.03,TURUNCU);
        for(int j=0;j<12;j++) {
            double h=kapi*3.31+j*.273;
            if(h<3.26)c.kutu(9.44,h,HAT,.14,.251,3.55,0x7894ae);
        }
        for(double d:new double[]{-1.17,2.14}) c.kutu(6.19,.009,d,7.64,.01,.084,SARI);
        for(int i=0;i<14;i++)c.kutu(1.12+i*.62,.005,-1.48,.3,.01,.11,BEYAZ);
        c.kutu(0,.011,4.77,20.45,.032,2.84,0x3d5268);
        for(int i=-9;i<=9;i++)c.kutu(i,.045,4.8,.48,.01,.05,BEYAZ);
        for(double a:new double[]{-4.5,3.5}) {
            c.kutu(a,.054,5.48,1.1,.01,.086,BEYAZ);
            for(int i:new int[]{-1,1})c.cubuk(a+.21,.064,5.48+i*.22,a+.54,.064,5.48,.076,BEYAZ);
        }
        for(int i=-10;i<10;i++)c.kutu(i+.5,.035,3.35,.99,.16,.18,i%2==0?BEYAZ:KOYU);
        for(int i=0;i<6;i++)c.kutu(-7.26,.062,3.69+.44*i,1.19,.012,.23,BEYAZ);
        for(double a:new double[]{-9.75,9.74}){
            c.kutu(a,0,3.15,.12,3,.12,KOYU);
            c.kutu(a,2.96,3.56,.13,.09,.94,KOYU);
            c.kutu(a,2.87,3.9,.18,.12,.54,DepoModelleri.ISIK);
        }
        for(int i=0;i<3;i++){
            c.kutu(-8.95+i*.5,.04,2.81,.38,.07,.38,KOYU);
            for(int j=0;j<4;j++)c.kutu(-8.95+i*.5,.1+j*.114,2.81,.3-j*.06,.115,.3-j*.06,j==2?BEYAZ:TURUNCU);
        }
    }

    private void bant(double kol) {
        m.golge(-5.18,HAT,6.9,1.36);
        for(double d:new double[]{HAT-.57,HAT+.57}){
            c.kutu(-5.18,.6,d,6.92,.29,.085,KOYU);
            c.kutu(-5.18,.82,d,6.95,.07,.093,TURUNCU);
            for(int i=0;i<5;i++)c.kutu(-8.45+1.63*i,0,d,.14,.68,.14,0x507396);
            c.kutu(-5.28,.89,d,.27,1.41,.16,MAVI);
        }
        c.kutu(-7.5,.74,HAT,2.1,.2,1.12,DepoModelleri.CELIK);
        c.kutu(-8.4,.92,-.17,.36,.41,.15,LAMBA);
        for(int i=0;i<25;i++)c.kutu(-6.39+(i+(m.zaman*8%1))*.18,.79,HAT,.154,.125,1.06,0xbad2e1);
        c.kutu(-5.28,2.24,HAT,.36,.21,1.51,KOYU);
        c.kutu(-5.3,2.16,HAT,.18,.082,1.1,0xffff454b);
        // Eklemli ayırıcı kol ve kavrama çeneleri
        c.kutu(-1.4,.01,-1.05,.94,.54,.87,KOYU);
        double h=2.06+Math.sin(kol*Math.PI)*.65;
        double a=-2.42+kol*2.42;
        c.cubuk(-1.4,.44,-1.05,-1.46,2.61,-1.27,.32,TURUNCU);
        c.cubuk(-1.46,2.61,-1.27,a,h+.38,HAT,.265,TURUNCU);
        c.teker(-1.46,2.61,-1.27,.245,.45,KOYU);
        c.kutu(a,h-.28,HAT,.23,.82,.23,KOYU);
        c.kutu(a,h-.32,HAT,1,.12,.24,SARI);
        for(double i:new double[]{-.46,.46})c.kutu(a+i,h-.68,HAT,.082,.41,.23,KOYU);
    }

    void ciz(PaketYolculugu.Adim adim,double oran,double zaman,Kargo secim,Map<String,Kargo> stok,int konum,boolean gece) {
        t=oran; kargo=secim; m.zaman=zaman; m.gece=gece; isaret=true;
        rx=rafX(konum); ry=rafY(konum);
        var a=adim.sahne();
        if(a==PaketYolculugu.Asama.TESLIM) { teslim(); return; }
        boolean yuk=a==PaketYolculugu.Asama.YUKLE, cikis=a==PaketYolculugu.Asama.CIKIS;
        boolean kurye=a==PaketYolculugu.Asama.KURYE;
        double git=kurye?ara(.68,1):cikis?ara(.12,1):0;
        double gel=a==PaketYolculugu.Asama.VARIS?1-ara(0,.22):0;
        double acilis=cikis?ara(0,.13):kurye?ara(.54,.68):0;
        bina(gece,Math.max(acilis,Math.min(1,gel*6)));
        raflar(stok,konum/GOZ*GOZ);
        double kol=a==PaketYolculugu.Asama.AYRIM?ara(.16,.83):0;
        bant(kol);
        m.kisi(-8.13,0,-.05,0,false,true);
        m.kisi(-6.65+Math.sin(zaman*.79)*1.47,0,2.38,Math.sin(zaman*5),true,false,Math.cos(zaman*.79)>0?1:-1);
        m.kisi(6.5+Math.sin(zaman*.58)*1.8,0,2.75,Math.sin(zaman*4),false,false,Math.cos(zaman*.58)>0?1:-1);
        // İkinci ekip sevk kapısına ayrılmış koridorda çalışır.
        double lift=6.99+1.37*Math.sin(zaman*.64);
        double yukseklik=.23+.42*(1+Math.cos(zaman*1.28));
        m.forklift(lift,-4.38,yukseklik);
        c.kutu(lift,yukseklik,-4.38,.86,.09,.81,0x95532c);
        c.kutu(lift,yukseklik+.1,-4.38,.79,.57,.76,0xdf9a49);
        c.kutu(lift,yukseklik+.1,-4.38,.14,.58,.77,0xffcca0);
        double kamyon=3.35+git*10+gel*10;
        boolean varis=a==PaketYolculugu.Asama.VARIS;
        boolean yolda=a==PaketYolculugu.Asama.YOL || a==PaketYolculugu.Asama.DONUS;
        double kapak=varis?ara(.22,.31):kurye?1-ara(.54,.68):yuk?1-ara(.84,1):1;
        double rampa=1-Math.min(1,(git+gel)*9);
        if(!yolda && rampa>0){
            for(int i=0;i<12;i++){
                double h=(i+1)*.065*rampa;
                c.kutu(2.91+i*.036,0,HAT,.038,h,1.8,i%3==0?SARI:0x486074);
            }
            for(int yon:new int[]{-1,1}) c.kutu(3.17,0,HAT+yon*1.09,.35,.72,.15,KOYU);
        }
        if(!yolda && kamyon<10.4) m.kamyon(kamyon,HAT,(cikis?0:kapak),kurye);
        if(!yuk && !kurye && a!=PaketYolculugu.Asama.RAF && a!=PaketYolculugu.Asama.VARIS)
            m.forklift(1.34,-2.34,.18);
        switch(a) {
            case KAYIT -> {
                x=-7.51; y=1.81+.18*(1-ara(0,.4)); z=HAT-.34*(1-ara(0,.38));
                m.koli(kargo,x,y-.87,z,.86,0,t>.55);
                if(t>.4)m.yazi(kargo.getAgirlikKg()+" kg",-8.4,1.14,-.08,.35,.2,KOYU);
            }
            case BANT -> {
                paket(-7.51+5.09*ara(0,1),.94,HAT);
                double lazer=-5.28+.12*Math.sin(zaman*18);
                c.kutu(lazer, .93, HAT,.036, Math.abs(x-lazer)<.43?.79:.02,1.04,0xffff3045);
            }
            case AYRIM -> paket(-2.42+kol*2.42,.94+Math.sin(kol*Math.PI)*.65,HAT);
            case RAF -> kaldir(ara(0,1),0);
            case YUKLE -> yukle(ara(0,.84));
            case CIKIS -> { isaret=false; x=kamyon+2; y=2; z=HAT; }
            case VARIS -> yukle(1-ara(.3,1));
            case KURYE -> {
                yukle(ara(0,.54));
                if(t>.54){isaret=false; x=kamyon+1.5;}
            }
            case SUBE -> paket(rx,ry,RAF);
            case SUBE_TESLIM -> {
                x=-7.51; y=2.25; z=HAT;
                m.koli(kargo,x,.94,z,.86,ara(.55,1),true);
            }
            case IADE -> paket(-7.51,.94,HAT);
            default -> isaret=false;
        }
    }

    private void yukle(double u) {
        double v=Math.min(1,u/.82);
        if (u<=.82) kaldir(1-v,2.58);
        else m.forklift(2.58,HAT,.82);
        if(u>.82) {
            isaret=u<.98;
            x=2.58+(u-.82)*10; y=1.69; z=HAT;
            if(u<1)m.koli(kargo,x,.82,HAT,.86,0,true);
        }
    }

    private void kaldir(double v,double bas) {
        double yatay=Math.clamp((v-.25)*2,0,1);
        double a=bas+(rx-bas)*yatay;
        double koridor=-3.03;
        double d=v<.25?HAT+(koridor-HAT)*v*4:v<.75?koridor:koridor+(RAF-koridor)*(v-.75)*4;
        double yuk=(bas==0?.94:.82)*(1-v)+ry*v+.24*Math.sin(v*Math.PI);
        m.forklift(a,d,yuk);
        paket(a,yuk,d);
    }

    private void teslim() {
        c.kutu(0,-.4,0,11,.4,6.4,ZEMIN);
        c.kutu(0,0,2.18,11,.03,2.06,0x405771);
        c.kutu(2.65,0,-2.26,5.4,3.69,1.73,BEYAZ);
        c.kutu(2.65,3.66,-2.26,5.64,.28,1.98,TURUNCU);
        for(int i=-5;i<6;i++)c.kutu(i,.037,2.27,.58,.01,.06,BEYAZ);
        for(double d:new double[]{.83,4.15}) {
            c.kutu(d,1,-1.28,1.18,.09,.29,0x5b7b96);
            c.kutu(d,1.08,-1.23,.069,1.25,.02,BEYAZ);
            c.kutu(d,1.73,-1.23,1,.064,.02,BEYAZ);
        }
        c.kutu(2.35,0,-1.33,1.48,2.52,.16,KOYU);
        c.kutu(2.84,1.05,-1.2,.15,.16,.12,SARI);
        for(double a:new double[]{.83,4.15}) c.kutu(a,1.07,-1.32,1,1.28,.14,m.gece?DepoModelleri.ISIK:MAVI);
        c.kutu(3.34,1.72,-1.28,.39,.32,.086,KOYU);
        m.yazi("12",3.34,1.88,-1.22,.26,.26,BEYAZ);
        agac(4.52,-.57);
        m.kamyon(-5.28,-1.5,0,true);
        double yol=ara(.01,.48), el=ara(.5,.73), ac=ara(.73,1);
        m.kisi(-2.66+3.64*yol,0,.3,Math.sin(t*32)*(1-yol),true,el<.5);
        m.kisi(2.65,0,.26,0,false,el>.5,-1);
        x=-2.66+3.64*yol+.5+.4*el; z=.3; y=1.58+ac*.18;
        m.koli(kargo,x,.69,z,.76,ac,true);
        if(t>.41 && t<.69) {
            c.kutu(2.24,1.05,.61,.34,.51,.07,KOYU);
            c.kutu(2.24,1.13,.65,.29,.36,.02,BEYAZ);
            for(int i=0;i<7;i++)for(int j=0;j<7;j++)
                if((i*i+j*5+i*j)%7<4)c.kutu(2.135+.035*i,1.19+.035*j,.67,.035,.036,.01,KOYU);
            c.kutu(2.24,1.16+.31*ara(.41,.69),.69,.36,.026,.01,DepoModelleri.TURKUAZ);
        }
    }
}
