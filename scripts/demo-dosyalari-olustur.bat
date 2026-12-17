@echo off
REM ==================================================================
REM  Sunum icin Masaustu'nde "DupDemo" klasoru olusturur.
REM  Icinde bilerek kopyalanmis dosyalar vardir (farkli isim/klasorlerde).
REM  Uygulamada "Klasor ekle" ile bu klasoru secip tarayin.
REM ==================================================================
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$d = Join-Path ([Environment]::GetFolderPath('Desktop')) 'DupDemo';" ^
  "Remove-Item $d -Recurse -Force -ErrorAction SilentlyContinue;" ^
  "foreach ($sub in 'Fotograflar','Indirilenler','Belgeler','Belgeler\Yedek','Belgeler\Yedek\Eski','Muzik') { New-Item -ItemType Directory -Force -Path (Join-Path $d $sub) | Out-Null };" ^
  "function Make($path, $sizeKB, $seed) { $r = New-Object System.Random $seed; $b = New-Object byte[] ($sizeKB*1024); $r.NextBytes($b); [IO.File]::WriteAllBytes((Join-Path $d $path), $b) };" ^
  "Make 'Fotograflar\tatil.jpg' 3500 1; Copy-Item (Join-Path $d 'Fotograflar\tatil.jpg') (Join-Path $d 'Indirilenler\tatil (1).jpg'); Copy-Item (Join-Path $d 'Fotograflar\tatil.jpg') (Join-Path $d 'Indirilenler\IMG_2041.jpg');" ^
  "Make 'Fotograflar\dogum_gunu.png' 2200 2; Copy-Item (Join-Path $d 'Fotograflar\dogum_gunu.png') (Join-Path $d 'Belgeler\Yedek\dogum_gunu kopya.png');" ^
  "Make 'Belgeler\odev.docx' 180 3; Copy-Item (Join-Path $d 'Belgeler\odev.docx') (Join-Path $d 'Belgeler\Yedek\odev.docx'); Copy-Item (Join-Path $d 'Belgeler\odev.docx') (Join-Path $d 'Belgeler\Yedek\Eski\odev_son_hali.docx');" ^
  "Make 'Muzik\sarki.mp3' 5200 4; Copy-Item (Join-Path $d 'Muzik\sarki.mp3') (Join-Path $d 'Indirilenler\sarki.mp3');" ^
  "Make 'Indirilenler\kurulum.zip' 12000 5; Copy-Item (Join-Path $d 'Indirilenler\kurulum.zip') (Join-Path $d 'Indirilenler\kurulum (2).zip');" ^
  "Make 'Belgeler\notlar.txt' 4 6; Make 'Belgeler\benzersiz.pdf' 900 7; Make 'Fotograflar\manzara.jpg' 2800 8;" ^
  "Write-Host ('Olusturuldu: ' + $d)"
echo.
echo Beklenen sonuc: 5 grup, 7 kopya, yaklasik 26 MB kazanilabilir alan.
pause
