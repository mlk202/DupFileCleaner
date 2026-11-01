import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.stream.Stream;

public class DupFileCleaner {

    public static String dosyaHashHesapla(Path dosyaYolu) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        
        try (InputStream is = Files.newInputStream(dosyaYolu)) {
            byte[] buffer = new byte[8192];
            int okunanBayt;
            while ((okunanBayt = is.read(buffer)) != -1) {
                digest.update(buffer, 0, okunanBayt);
            }
        }
        
        byte[] hashBytes = digest.digest();
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    public static void klasoruAnalizEt(Path kaynakKlasor) {
        HashMap<String, Path> benzersizDosyalar = new HashMap<>();
        long[] kurtarilanAlan = {0};

        try (Stream<Path> yollar = Files.walk(kaynakKlasor)) {
            yollar.filter(Files::isRegularFile).forEach(dosya -> {
                try {
                    String hash = dosyaHashHesapla(dosya);
                    
                    if (benzersizDosyalar.containsKey(hash)) {
                        long boyut = Files.size(dosya);
                        kurtarilanAlan[0] += boyut;
                        System.out.println("Siliniyor (Kopya): " + dosya.getFileName());
                        Files.delete(dosya); 
                    } else {
                        benzersizDosyalar.put(hash, dosya);
                        dosyayiTasnifEt(dosya, kaynakKlasor);
                    }
                } catch (Exception e) {
                    System.out.println("Hata: " + dosya.getFileName());
                }
            });
            System.out.println("Toplam kurtarılan alan: " + (kurtarilanAlan[0] / (1024 * 1024)) + " MB");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void dosyayiTasnifEt(Path dosya, Path anaKlasor) throws Exception {
        String dosyaAdi = dosya.getFileName().toString();
        int noktaIndeksi = dosyaAdi.lastIndexOf('.');
        
        if (noktaIndeksi > 0) {
            String uzanti = dosyaAdi.substring(noktaIndeksi + 1).toLowerCase();
            String kategori = switch (uzanti) {
                case "pdf", "doc", "docx", "txt" -> "Belgeler";
                case "png", "jpg", "jpeg", "gif" -> "Resimler";
                case "zip", "rar", "7z" -> "Arşivler";
                default -> "Diger";
            };
            
            Path hedefDizin = anaKlasor.resolve(kategori);
            if (!Files.exists(hedefDizin)) {
                Files.createDirectories(hedefDizin);
            }
            
            Path hedefDosya = hedefDizin.resolve(dosyaAdi);
            if (!Files.exists(hedefDosya) && !dosya.equals(hedefDosya)) {
                Files.move(dosya, hedefDosya, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    public static void main(String[] args) {
        Path testKlasoru = Paths.get("/Users/ahmetalperendogan/Desktop/TestKlasoru");
        
        System.out.println("Analiz ve temizlik başlıyor...");
        klasoruAnalizEt(testKlasoru);
        System.out.println("İşlem tamamlandı!");
    }
}
    
}
