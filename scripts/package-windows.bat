@echo off
REM ==================================================================
REM  DupFileCleaner - Windows paketi olusturma
REM  Sonuc: dist\DupFileCleaner\DupFileCleaner.exe  (Java gomulu)
REM         dist\DupFileCleaner-Windows.zip          (siteye konacak dosya)
REM  Gereken: JDK 17 veya 21 (jpackage JDK ile birlikte gelir)
REM  Not: Calistirmadan once acik olan DupFileCleaner penceresini kapatin.
REM ==================================================================
setlocal
cd /d "%~dp0\.."

set JPACKAGE=jpackage
REM JAVA_HOME tanimli degilse C:\Program Files\Java altindaki JDK aranir
for /d %%D in ("%ProgramFiles%\Java\jdk-*") do if exist "%%D\bin\jpackage.exe" set JPACKAGE="%%D\bin\jpackage.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set JPACKAGE="%JAVA_HOME%\bin\jpackage.exe"

echo [1/4] Uygulama derleniyor...
call gradlew.bat :desktop:collectJars
if errorlevel 1 goto :error

echo [2/4] Exe olusturuluyor (1-2 dakika surebilir)...
if exist dist rmdir /s /q dist
%JPACKAGE% --type app-image ^
  --name DupFileCleaner ^
  --app-version 1.0.0 ^
  --vendor "DupFileCleaner" ^
  --input desktop\build\jpackage-input ^
  --main-jar desktop-1.0.0.jar ^
  --main-class com.dupfilecleaner.desktop.Launcher ^
  --icon desktop\src\main\resources\com\dupfilecleaner\desktop\icons\app.ico ^
  --java-options "-Dfile.encoding=UTF-8" ^
  --dest dist
if errorlevel 1 goto :error

echo [3/4] Zip hazirlaniyor...
powershell -NoProfile -Command "Compress-Archive -Path 'dist\DupFileCleaner' -DestinationPath 'dist\DupFileCleaner-Windows.zip' -Force"
if errorlevel 1 goto :error

echo [4/4] Masaustune kisayol ekleniyor...
powershell -NoProfile -Command "$s = (New-Object -ComObject WScript.Shell).CreateShortcut([Environment]::GetFolderPath('Desktop') + '\DupFileCleaner.lnk'); $s.TargetPath = (Resolve-Path 'dist\DupFileCleaner\DupFileCleaner.exe').Path; $s.WorkingDirectory = (Resolve-Path 'dist\DupFileCleaner').Path; $s.Save()"

echo.
echo TAMAM!
echo   Masaustundeki "DupFileCleaner" kisayoluna cift tiklayarak acabilirsiniz.
echo   Program dosyasi: dist\DupFileCleaner\DupFileCleaner.exe
echo   Siteye koymak:  dist\DupFileCleaner-Windows.zip
goto :eof

:error
echo.
echo HATA: Paketleme basarisiz oldu. Yukaridaki mesaji kontrol edin.
echo  - "jpackage taninmiyor" diyorsa JDK kurulu degil veya JAVA_HOME ayarli degil.
exit /b 1
