// Sadece geçici sunum QR'ı. Normal teslimat işlemlerine yönlendirilmez.
final class SunumHatti {
    private String kod="";
    private long son;
    private boolean okundu;

    void yayinla(String yeni){
        if(!kod.equals(yeni)) okundu=false;
        kod=yeni;
        son=System.currentTimeMillis()+15000;
    }
    String kod(){return System.currentTimeMillis()<son?kod:"";}
    String onay(){return okundu?kod():"";}
    boolean tara(String gelen){
        if(gelen.isBlank() || !gelen.equals(kod()))return false;
        okundu=true;
        return true;
    }
}
