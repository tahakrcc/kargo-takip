import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

final class TeslimBelgesi implements Serializable {
    private static final long serialVersionUID=1L;
    private record Kanit(String ad,String zaman,Kurye kurye,byte[] imza,byte[] foto) implements Serializable {}
    private final Map<String,Kanit> kayit=new HashMap<>();
    private final KargoSistemi s;
    TeslimBelgesi(KargoSistemi s){this.s=s;}
    private byte[] oku(String yol)throws IOException{
        if(yol.isBlank()) return null;
        Path p=Path.of(yol);
        if(!Files.isRegularFile(p) || Files.size(p)>3_000_000) throw new IOException("En fazla 3 MB görsel seçin.");
        try(var in=ImageIO.createImageInputStream(p.toFile())){
            var okuyucular=ImageIO.getImageReaders(in);
            if(!okuyucular.hasNext()) throw new IOException("PNG veya JPEG dosyası seçin.");
            var r=okuyucular.next();
            try{
                r.setInput(in);
                if(!List.of("png","jpeg").contains(r.getFormatName().toLowerCase(Locale.ROOT)) ||
                    (long)r.getWidth(0)*r.getHeight(0)>16000000) throw new IOException("En fazla 16 MP PNG veya JPEG seçin.");
                var img=r.read(0);
                var b=new ByteArrayOutputStream();
                ImageIO.write(img,"png",b);
                if(b.size()>6_000_000) throw new IOException("Daha küçük bir görsel seçin.");
                return b.toByteArray();
            }finally{r.dispose();}
        }
    }
    void ekle(Hesap h,String no,String ad,String imza,String foto)throws IOException{
        Kargo k=s.kargoBul(no);
        if(!s.gorevler(h).contains(k) || !k.zimmetli() || k.teslimatBasarisizMi() || ad.codePoints().filter(Character::isLetter).count()<2)
            throw new IllegalArgumentException("Aktif zimmet ve imzalayanın adı gerekli.");
        s.dagitim().kontrol(k,ad);
        kayit.put(k.getTakipNumarasi(),new Kanit(ad,SunumSaati.tarih(),h.getKurye(),oku(imza),oku(foto)));
        k.notEkle("Teslimat belgesi eklendi.");
    }
    void kontrol(Kargo k,String ad){
        var b=kayit.get(k.getTakipNumarasi());
        if(b!=null && (!b.ad().equalsIgnoreCase(ad.strip()) || !b.kurye().equals(k.getKurye())))
            throw new IllegalArgumentException("Belgedeki imza sahibini ve kuryeyi kontrol edin.");
    }
    void temizle(Kargo k){kayit.remove(k.getTakipNumarasi());}
    String aktar(Hesap h,String no)throws IOException{
        Yonetim.personel(h);
        Kargo k=s.kargoBul(no);
        var b=kayit.get(k.getTakipNumarasi());
        if(b==null || k.getDurum()!=KargoDurumu.TESLIM_EDILDI) throw new IllegalStateException("Tamamlanmış teslim belgesi yok.");
        var p=Files.createTempDirectory(Files.createDirectories(Path.of("fisler")),k.getTakipNumarasi()+"-");
        if(b.imza()!=null) Files.write(p.resolve("imza.png"),b.imza());
        if(b.foto()!=null) Files.write(p.resolve("foto.png"),b.foto());
        Files.writeString(p.resolve("teslim.txt"),k.getTakipNumarasi()+" · "+b.zaman()+" · "+b.ad()+" · "+b.kurye());
        return p.toAbsolutePath().toString();
    }
}
