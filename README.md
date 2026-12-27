# Schermtimer / Screen Timer 1.1

[Download Android APK](downloads/Schermtimer.apk?raw=true) · [SHA-256](downloads/SHA256SUMS) · [Android-broncode / source](src/nl/pixel/screentimer)

Persoonlijke Android-app die tijdens een handmatig gestarte sessie de schermtimeout voor de hele telefoon verlengt, ook tijdens gebruik van andere apps. Geen internettoegang, overlays, toegankelijkheidsdienst of root nodig.

Voor Android 8 of nieuwer. Met NL/EN-knoppen, een zichtbare aftelling, een duur van 1–720 minuten en een optionele stop bij wegvallen van USB-voeding. Je taalkeuze en invoer blijven bewaard. Als de toestemming ontbreekt, brengt Start je naar de Android-instelling; na toestaan en terugkeren start de aangevraagde timer.

## Installeren

1. Download de APK via de link bovenaan, of bouw met `powershell -ExecutionPolicy Bypass -File .\build.ps1`.
2. Kopieer de APK via Verkenner naar de Download-map op je Pixel.
3. Open de APK op je telefoon vanuit de app Bestanden. Geef die app toestemming om deze APK te installeren als Android daarom vraagt.
4. Open Schermtimer en kies **Toestemming voor schermtimeout**. Schakel **Systeeminstellingen wijzigen toestaan** in en ga terug.
5. Kies de duur en druk op **Start schermtimer**. Sta meldingen toe voor de stopknop in het meldingenpaneel.

Alternatief met USB-debugging: `adb install -r build/Schermtimer.apk`. Bestandsoverdracht maakt je telefoon niet automatisch bereikbaar via adb.

## Gedrag en beperkingen

- Je kunt tijdens de sessie andere apps openen. Zonder USB-vinkje blijft de timer ook na loskoppelen actief.
- De USB-optie controleert USB-voeding, geen actieve computer/dataverbinding. Sommige USB-C-computers/opladers worden door Android anders als voedingsbron gerapporteerd; de optie moet op het toestel worden gecontroleerd.
- De oorspronkelijke timeout wordt bewaard en na stoppen of aflopen hersteld. Een tussentijdse handmatige wijziging van de timeout wordt gerespecteerd.
- Na afloop geldt de normale timeout; de app vergrendelt het scherm niet geforceerd. Handmatig uitschakelen van het scherm stopt de sessie. Een reeds vergrendelde telefoon wordt niet ontgrendeld.
- De service heeft een blijvende melding. Wegvegen van de app uit Recente apps stopt de sessie niet.
- Geforceerd stoppen, een crash of intrekken van de toestemming kan direct herstel verhinderen. Open dan de app opnieuw en geef zo nodig opnieuw toestemming; druk op Stop. Na een normale herstart probeert de app eveneens te herstellen.
- Als vangnet is de tijdelijke timeout eindig (sessieduur plus een minuut, of de oorspronkelijke timeout als die langer was). Bij een abrupt beëindigd proces kan aanraken van het scherm die inactiviteitstijd opnieuw laten beginnen.
- Beheerbeleid en energiebesparingsfuncties van Android kunnen voorrang hebben. Controleer het gedrag op je eigen Pixel voordat je erop vertrouwt.

## Bouwen

De build gebruikt de reeds aanwezige Android SDK 34/build-tools 34.0.0 en Java 11; er zijn geen Gradle- of netwerkdownloads nodig. Met parameters `-Sdk` en `-Java` kun je andere lokale installatielocaties opgeven.

De APK is lokaal met een ontwikkelsleutel ondertekend en bedoeld voor eigen installatie. Bewaar `build/local-debug.keystore` om latere versies over dezelfde app te kunnen installeren. De app richt zich op API 34 en gebruikt uitsluitend Java/platform-API's, zonder native bibliotheken.

De download is dezelfde ontwikkelbuild die op de Pixel is geïnstalleerd. De privésleutel en tijdelijke buildbestanden worden niet gepubliceerd. Een nieuwe sleutel kan de bestaande installatie niet bijwerken zonder die eerst te verwijderen. De app is niet via de Play Store uitgegeven.

## Controle op het toestel

1. Noteer je huidige schermtimeout. Start een timer van 1 minuut en open een andere app; blijf even van het scherm af.
2. Controleer dat het scherm gedurende de sessie aanblijft, de aftelling loopt en de vorige timeout na afloop terugstaat.
3. Start opnieuw en stop via de melding; controleer herstel.
4. Test USB loskoppelen met het vinkje aan en uit.
5. Test de aan-uitknop, heropenen na geforceerd stoppen en opnieuw opstarten.

De APK-build en handtekening zijn op de pc te controleren; functioneel gedrag vereist een aangesloten of handmatig bediende telefoon.

Op de Pixel zijn starten via de knop, de voortlopende aftelling, de globale timeout, wisselen naar Engels tijdens een sessie, afloop na één minuut en handmatig stoppen met herstel van de oude timeout gecontroleerd.

De instrumentatietest staat onder `tests`. Bouw eerst de app en vervolgens de test met `powershell -ExecutionPolicy Bypass -File tests/build.ps1` (de test gebruikt de lokale app-signeersleutel). Installeer `build/Schermtimer.apk` en `tests/build/TimerTests.apk` via adb en voer `adb shell am instrument -w nl.pixel.screentimer.tests/.TimerTest` uit. Verwijder daarna alleen de testmodule met `adb uninstall nl.pixel.screentimer.tests`. De test start een sessie van één minuut, wijzigt de taal en herstelt de normale timeout; voer hem uit wanneer er geen eigen timersessie loopt.

## English

Screen Timer keeps your Android screen awake during a user-started countdown, including while you use other apps. Choose 1–720 minutes, switch between Dutch and English, and optionally stop when USB power disconnects. The app restores your previous screen timeout when the session ends or you press Stop. The power button still works; it does not unlock a locked phone.

Download the APK, open it on Android 8 or newer and allow installation from the file-opening app if Android asks. In Screen Timer, grant permission to modify system settings, return to the app and start your timer. Allow notifications for the stop button in the notification panel.

Build on Windows with Java 11 or newer and Android SDK platform/build-tools 34.0.0 using `powershell -ExecutionPolicy Bypass -File build.ps1`. Set `-Java` and `-Sdk` for different tool locations. No Gradle or network downloads are needed. Keep the local signing key private and retain it for updates.

After force-stop, a crash or revoked permission, reopen the app and grant permission again if needed to restore the previous timeout. The temporary timeout is finite as a fallback. Device management and Android power settings may take precedence. USB power detection does not prove an active computer data connection. No internet access or usage history is involved.
