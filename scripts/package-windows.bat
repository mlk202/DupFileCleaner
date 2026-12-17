@echo off
REM ==================================================================
REM  DupFileCleaner - Windows paketi olusturma
REM  Sonuc: dist\DupFileCleaner-Setup.exe  (tek dosyalik kurulum, Java gomulu)
REM  Gereken: JDK 17+  ve  Inno Setup 6  (kurmak icin: winget install JRSoftware.InnoSetup)
REM  Not: Calistirmadan once acik olan DupFileCleaner penceresini kapatin.
REM ==================================================================
setlocal
cd /d "%~dp0\.."

set JPACKAGE=jpackage
REM JAVA_HOME tanimli degilse C:\Program Files\Java altindaki JDK aranir
for /d %%D in ("%ProgramFiles%\Java\jdk-*") do if exist "%%D\bin\jpackage.exe" set JPACKAGE="%%D\bin\jpackage.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set JPACKAGE="%JAVA_HOME%\bin\jpackage.exe"

REM Inno Setup derleyicisi (ISCC.exe) aranir
set ISCC=
if exist "%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe" set ISCC="%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe"
if exist "%ProgramFiles%\Inno Setup 6\ISCC.exe" set ISCC="%ProgramFiles%\Inno Setup 6\ISCC.exe"
if exist "%ProgramFiles(x86)%\Inno Setup 6\ISCC.exe" set ISCC="%ProgramFiles(x86)%\Inno Setup 6\ISCC.exe"
if not defined ISCC goto :noinno

echo [1/3] Uygulama derleniyor...
call gradlew.bat :desktop:collectJars
if errorlevel 1 goto :error

echo [2/3] Uygulama paketleniyor (1-2 dakika surebilir)...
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

echo [3/3] Kurulum dosyasi olusturuluyor...
%ISCC% /Q installer\DupFileCleaner.iss
if errorlevel 1 goto :error

echo.
echo TAMAM!
echo   Kurulum dosyasi: dist\DupFileCleaner-Setup.exe
echo   Bu dosyayi GitHub Release'e yukleyin. Kendi bilgisayarinizda da cift tiklayip kurabilirsiniz.
goto :eof

:noinno
echo.
echo HATA: Inno Setup bulunamadi. Tek dosyalik kurulum (.exe) icin gerekli.
echo   Kurmak icin bu pencerede sunu yazin:   winget install JRSoftware.InnoSetup
echo   Ya da https://jrsoftware.org/isdl.php adresinden indirip kurun. Sonra bu scripti tekrar calistirin.
exit /b 1

:error
echo.
echo HATA: Paketleme basarisiz oldu. Yukaridaki mesaji kontrol edin.
echo  - "Failed to clean up stale outputs": acik olan DupFileCleaner penceresini kapatip .\gradlew.bat --stop yazin.
exit /b 1
