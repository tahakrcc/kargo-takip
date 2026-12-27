import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

final class Belge {
    static Path yaz(String ad,String metin,boolean excel) throws IOException {
        Path klasor=Files.createDirectories(Path.of("fisler"));
        Path dosya=Files.createTempFile(klasor,ad+"-",excel?".xlsx":".pdf");
        if(excel) excel(dosya,metin); else pdf(dosya,metin);
        return dosya.toAbsolutePath();
    }
    private static void ekle(ZipOutputStream z,String ad,String xml)throws IOException{
        z.putNextEntry(new ZipEntry(ad));
        z.write(xml.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }
    static void excel(Path p,String metin)throws IOException{
        String ns="http://schemas.openxmlformats.org/",tablo=ns+"spreadsheetml/2006/main",rel=ns+"officeDocument/2006/relationships";
        String bas="<Relationships xmlns='"+ns+"package/2006/relationships'><Relationship Id='rId1' Type='"+rel;
        try(var z=new ZipOutputStream(Files.newOutputStream(p))){
            ekle(z,"[Content_Types].xml","<Types xmlns='"+ns+"package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Override PartName='/xl/workbook.xml' ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml'/></Types>");
            ekle(z,"_rels/.rels",bas+"/officeDocument' Target='xl/workbook.xml'/></Relationships>");
            ekle(z,"xl/_rels/workbook.xml.rels",bas+"/worksheet' Target='worksheets/sheet1.xml'/></Relationships>");
            ekle(z,"xl/workbook.xml","<workbook xmlns='"+tablo+"' xmlns:r='"+rel+"'><sheets><sheet name='Operasyon' sheetId='1' r:id='rId1'/></sheets></workbook>");
            var b=new StringBuilder("<worksheet xmlns='"+tablo+"'><cols><col min='1' max='5' width='23' customWidth='1'/></cols><sheetData>");
            for(String satir:metin.lines().toList()){
                b.append("<row>");
                for(String v:satir.split("\t")){
                    String t=v.replaceAll("[\\p{Cntrl}]","").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
                    b.append(t.matches("-?[0-9]+")?"<c><v>"+t+"</v></c>":"<c t='inlineStr'><is><t>"+t+"</t></is></c>");
                }
                b.append("</row>");
            }
            ekle(z,"xl/worksheets/sheet1.xml",b+"</sheetData></worksheet>");
        }
    }
    private final ByteArrayOutputStream veri=new ByteArrayOutputStream();
    private final ArrayList<Integer> adres=new ArrayList<>();
    private void yaz(String s){veri.writeBytes(s.getBytes(StandardCharsets.US_ASCII));}
    private void nesne(String bilgi,byte[] akim){
        adres.add(veri.size());
        yaz(adres.size()+" 0 obj\n<< "+bilgi);
        if(akim==null) yaz(" >>");
        else {yaz(" /Length "+akim.length+" >>\nstream\n");veri.writeBytes(akim);yaz("\nendstream");}
        yaz("\nendobj\n");
    }
    static void pdf(Path p,String metin)throws IOException{
        var b=new Belge();
        var satirlar=new ArrayList<String>();
        for(String satir:metin.lines().toList()){
            String t=satir.replace("\t","     ");
            while(t.length()>84){satirlar.add(t.substring(0,84));t=t.substring(84);}
            satirlar.add(t);
        }
        int adet=Math.max(1,(satirlar.size()+43)/44);
        b.yaz("%PDF-1.4\n");
        b.nesne("/Type /Catalog /Pages 2 0 R",null);
        StringBuilder dizi=new StringBuilder();
        for(int i=0;i<adet;i++) dizi.append((3+i*3)+" 0 R ");
        b.nesne("/Type /Pages /Count "+adet+" /Kids ["+dizi+"]",null);
        for(int i=0;i<adet;i++){
            var resim=new BufferedImage(1190,1684,BufferedImage.TYPE_INT_RGB);
            var g=resim.createGraphics();
            g.setColor(Color.WHITE);g.fillRect(0,0,1190,1684);
            g.setColor(new Color(0x245bc4));g.setFont(new Font("SansSerif",Font.BOLD,30));
            g.drawString("TK Kargo     /     "+(i+1)+" – "+adet,70,78);
            g.setFont(new Font("Monospaced",Font.PLAIN,20));g.setColor(new Color(0x162d49));
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            for(int j=0;j<44 && i*44+j<satirlar.size();j++) g.drawString(satirlar.get(i*44+j),70,150+34*j);
            g.dispose();
            var jpg=new ByteArrayOutputStream();ImageIO.write(resim,"jpeg",jpg);
            b.nesne("/Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /XObject << /Im "+(5+i*3)+" 0 R >> >> /Contents "+(4+i*3)+" 0 R",null);
            b.nesne("","q 595 0 0 842 0 0 cm /Im Do Q".getBytes(StandardCharsets.US_ASCII));
            b.nesne("/Type /XObject /Subtype /Image /Width 1190 /Height 1684 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode",jpg.toByteArray());
        }
        int konum=b.veri.size(),adetN=b.adres.size()+1;
        b.yaz("xref\n0 "+adetN+"\n0000000000 65535 f \n");
        for(int a:b.adres) b.yaz(String.format(Locale.ROOT,"%010d 00000 n \n",a));
        b.yaz("trailer\n<< /Size "+adetN+" /Root 1 0 R >>\nstartxref\n"+konum+"\n%%EOF\n");
        Files.write(p,b.veri.toByteArray());
    }
}
