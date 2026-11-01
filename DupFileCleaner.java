import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

public class DupFileCleaner{
    public static void main(String[] args){

        String folderPath = "test_files";
        Path sourceFolder = Paths.get(folderPath);//işlem yapabilecek nesneye dönüştürme

        Map<String, Path> seenFiles = new HashMap<>();//taranan dosya konumlarını saklamak

        System.out.println("Scanning folder: " + sourceFolder.getFileName());

        try (Stream<Path> paths = Files.walk(sourceFolder)) {
            //files.walk:belirtilen klasöre girer her şeyi tek tek akışa sokar
            //try(...):tarama bitince taramayı kapatır
            
            paths.filter(Files::isRegularFile).forEach(filePath -> {
            //filter():files.walk klasörleri getirir.Klasör elenir txt,pdf ile igileniriz
            //foreach():filtreden geçenleri parantez içi işlemlerle çağırır
            
                String fileHash = getSHA256HASH(filePath);
                //Her dosya için SHA-256 parmak izi(hash) hesaplıyoruz.
            
                if (seenFiles.containsKey(fileHash)) {
                //Bu hash şifresi daha önce hafıza defterimizde var mı 
                // diye kontrol ediyoruz
                    System.out.println("[DUPLICATE FOUND!] " + filePath.getFileName() 
                                     + " is a copy of " + seenFiles.get(fileHash).getFileName());
                } else {
                //Eğer yoksa bu benzersiz (unique) bir dosyadır;deftere kaydediyoruz. 
                    seenFiles.put(fileHash, filePath);
                    System.out.println("[UNIQUE FILE] " + filePath.getFileName());
                }
            });

        } catch (Exception e) {
            System.out.println("Error during scanning: " + e.getMessage());
        }
    }
    


public static String getSHA256HASH(Path filepath){
    try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            
            // Dosyayı akış (stream) olarak açıp içeriğini okuyoruz
            try (InputStream is = Files.newInputStream(filepath)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            
            // Okunan verilerden şifre baytlarını oluşturuyoruz
            byte[] hashBytes = digest.digest();
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString(); // Üretilen şifreyi yazı olarak geri döndürüyoruz
            
        } catch (Exception e) {
            System.out.println("Hash hesaplanamadı: " + filepath);
            return null;
        }
    }
 
}

