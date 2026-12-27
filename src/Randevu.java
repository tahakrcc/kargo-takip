import java.time.*;
import java.util.List;
import java.util.stream.IntStream;

final class Randevu {
    static List<Integer> saatler(LocalDate tarih, LocalDateTime simdi) {
        return List.of(9,12,15,18).stream().filter(s -> tarih.atTime(s,0).isAfter(simdi)
            && !tarih.atTime(s,0).isAfter(simdi.plusDays(14))).toList();
    }

    static List<LocalDate> gunler(LocalDateTime simdi) {
        return IntStream.rangeClosed(0,14).mapToObj(i -> simdi.toLocalDate().plusDays(i))
            .filter(gun -> !saatler(gun,simdi).isEmpty()).toList();
    }

    static String aralik(int saat) { return String.format("%02d.00 – %02d.00",saat,saat+3); }
}
