<div align="center">

<img src="docs/screenshots/app_icon.png" width="96" alt="">

# Network88

**Aplikacja na Androida, która mierzy prędkość internetu i zapisuje historię wyników.**

[🇬🇧 English](README.md) · 🇵🇱 Polski

[![CI](https://github.com/pi0trdotsys/Network88-Android/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/Network88-Android/actions/workflows/ci.yml)
[![Wydanie](https://img.shields.io/github/v/release/pi0trdotsys/Network88-Android)](https://github.com/pi0trdotsys/Network88-Android/releases/latest)
![Android 5+](https://img.shields.io/badge/Android-5%2B-3DDC84?logo=android&logoColor=white)
[![Licencja](https://img.shields.io/github/license/pi0trdotsys/Network88-Android)](LICENSE)

[**Pobierz**](https://github.com/pi0trdotsys/Network88-Android/releases/latest) · [Lista zmian](CHANGELOG.md) · [Zgłoś problem](https://github.com/pi0trdotsys/Network88-Android/issues)

</div>

Jeden przycisk mierzy pobieranie, wysyłanie i ping w około 20 sekund. Test używa kilku połączeń naraz, więc na szybkim łączu nie zaniża wyniku. Każdy wynik trafia do historii zapisanej tylko w telefonie.

Aplikacja jest po angielsku, więc nazwy z ekranu są tu podane z tłumaczeniem.

## Zrzuty ekranu

| Wynik testu | Historia |
|---|---|
| <img src="docs/screenshots/home.png" width="240" alt="Ekran główny: okrągły wskaźnik z wynikiem 94,2 Mb/s, pobieranie, wysyłanie, ping, adres IP, maska podsieci i przycisk Run test again"> | <img src="docs/screenshots/history.png" width="240" alt="Historia pomiarów: lista wyników z datą, pobieraniem, wysyłaniem, pingiem, adresem IP i maską podsieci"> |

*Na ekranach są przykładowe dane. Nowsze wersje mają na ekranie głównym także przycisk **Updates** (aktualizacje).*

Powiadomienie po teście:

<img src="docs/screenshots/notification.png" width="420" alt="Powiadomienie po angielsku: da się używać, ale wolno, pobieranie 9,9 Mb/s, wysyłanie 9,5 Mb/s, dotknij, żeby otworzyć Network88 i powtórzyć test">

## Funkcje

- **Prędkość pobierania i wysyłania:** w Mb/s, na okrągłym wskaźniku, który porusza się w trakcie testu.
- **Ping:** czas, po którym odpowiada google.com, w milisekundach.
- **Twój adres w sieci Wi-Fi:** adres IP telefonu w sieci lokalnej i maska podsieci.
- **Ocena prostymi słowami:** powiadomienie po teście mówi, czy połączenie jest szybkie, czy wolne, a po dotknięciu otwiera aplikację.
- **Historia:** 100 ostatnich wyników z datą. Ostatni widać na ekranie od razu po otwarciu aplikacji.
- **Test, który nie przepada:** trwa dalej, gdy obrócisz telefon.
- **Aktualizacje z wnętrza aplikacji:** najpierw widzisz wszystkie zmiany, potem aplikacja pobiera, sprawdza i instaluje nową wersję.

## Jak zacząć

### Instalacja

1. Na telefonie z Androidem 5 lub nowszym pobierz `Network88-<wersja>.apk` z [najnowszego wydania](https://github.com/pi0trdotsys/Network88-Android/releases/latest).
2. Otwórz plik. Android zapyta, czy przeglądarka może instalować aplikacje; zezwól i potwierdź.
3. Na nowych telefonach instalację może zatrzymać Google Play Protect, bo aplikację zbudowano dla starszego Androida. Jeśli ufasz temu projektowi, wybierz **Więcej szczegółów**, a potem **Zainstaluj mimo to**.
4. Otwórz aplikację i dotknij **Run speed test** (uruchom test prędkości).

Test przez około 20 sekund wykorzystuje całe łącze. Przy 100 Mb/s samo pobieranie to około 125 MB, więc uważaj na dane komórkowe.

### Aktualizacja

Aplikacja szuka nowej wersji po otwarciu, najwyżej co 6 godzin. Raz na dobę sprawdza też w tle, także gdy nikt jej nie otwiera, i wysyła jedno powiadomienie na wersję: z listą zmian i przyciskiem **Zaktualizuj**. Powiadomienia wyłączysz polem w oknie **Updates** (aktualizacje). Przed aktualizacją wypisuje wszystkie zmiany od Twojej wersji, także z pominiętych wydań. Potem pobiera plik APK, sprawdza jego sumę SHA-256, nazwę pakietu, wersję i podpis i oddaje go Androidowi. Za pierwszym razem Android zapyta, czy Network88 może instalować aplikacje. Historia zostaje, a po aktualizacji aplikacja raz pokazuje, co nowego.

Możesz też sprawdzić to samodzielnie przyciskiem **Updates** (aktualizacje) na ekranie głównym, gdzie zostaje historia zmian. Aktualizacja i test prędkości nigdy nie działają jednocześnie.

Wersje starsze niż 2.2 nie umieją się aktualizować. Zainstaluj raz nowy plik APK na starą aplikację. Na Androidzie starszym niż 7.0 aplikacja nie szuka aktualizacji, więc tam robi się to zawsze w ten sposób.

### Budowanie ze źródeł

Potrzebujesz JDK 17 i Android SDK (API 31).

```sh
git clone https://github.com/pi0trdotsys/Network88-Android.git
cd Network88-Android
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Własna kompilacja ma inny podpis niż wydana, więc najpierw odinstaluj wydaną aplikację. To usuwa jej historię.

## Jak działa test

1. Pobieranie i wysyłanie są mierzone po kolei, żeby nie odbierały sobie łącza.
2. Do pobierania aplikacja otwiera 6 połączeń naraz, do wysyłania 4, wszystkie z bliskim serwerem Cloudflare (`speed.cloudflare.com`), i sumuje przesłane dane. Jedno połączenie z odległym serwerem nie wypełni szybkiego łącza, dlatego proste testy zaniżają wynik.
3. Każda część trwa około 10 sekund. Pierwsze 2 się nie liczą, bo połączenie potrzebuje chwili, żeby się rozpędzić.
4. Na końcu aplikacja wysyła jeden ping do google.com.

Skala wskaźnika jest logarytmiczna, pełna przy 1000 Mb/s. Ocena zależy tylko od prędkości pobierania:

| Pobieranie | Ocena |
|---|---|
| od 150 Mb/s | ⚡ Blazing fast connection (błyskawiczne połączenie) |
| od 50 Mb/s | 🚀 Fast connection (szybkie połączenie) |
| od 15 Mb/s | ✅ Solid connection (solidne połączenie) |
| od 5 Mb/s | 🐢 Usable, but slow (da się używać, ale wolno) |
| poniżej 5 Mb/s | ⚠️ Very slow connection (bardzo wolne połączenie) |

## Plik historii

Aplikacja trzyma wyniki w pliku `measurements.json` w swojej prywatnej pamięci, od najnowszego, najwyżej 100. **Clear history** (wyczyść historię) w menu ekranu historii usuwa wszystkie. Jeden wpis wygląda tak:

```json
{
  "timestamp": 1751800200000,
  "downloadMbps": 94.2,
  "uploadMbps": 12.7,
  "pingMs": 24,
  "ipAddress": "192.168.0.14",
  "subnetMask": "255.255.255.0"
}
```

`timestamp` to czas w milisekundach od 1970 roku. `pingMs` ma wartość `-1`, gdy nie było odpowiedzi, a bez Wi-Fi adres i maska są puste.

## Prywatność

- Wyniki, razem z lokalnym adresem IP, zostają w telefonie. Jeśli w telefonie włączona jest kopia zapasowa Androida, może je objąć. Nie ma konta ani analityki.
- Aplikacja łączy się z trzema miejscami: z Cloudflare w trakcie testu, skąd pobiera i dokąd wysyła dane bez znaczenia, z google.com dla pingu i z GitHubem po listę wydań tego projektu (po otwarciu aplikacji i raz na dobę w tle) oraz aktualizację, o którą poprosisz. Nie wysyła niczego o Tobie ani o wynikach; każde z tych miejsc widzi adres IP, jak każda strona.

## Technologie

- **Aplikacja na Androida:** Java, Material Components (ciemny motyw), AndroidX (AppCompat, ConstraintLayout, RecyclerView), View Binding; wskaźnik rysuje własny widok aplikacji
- **Test prędkości:** [OkHttp](https://github.com/square/okhttp)
- **Historia:** JSON, przez `org.json`
- **Wersje Androida:** od 5.0 (`minSdk 21`), budowana dla Androida 12 (`targetSdk 31`)
- **GitHub Actions:** testy, budowanie, kontrole bezpieczeństwa i wydania

## Dla deweloperów

Kod jest w `app/src/main/java/com/example/network88/`.

| Plik lub folder | Co robi |
|---|---|
| `MainActivity.java` | ekran główny, ping, adres i powiadomienie |
| `SpeedGaugeView.java` | wskaźnik |
| `speedtest/` | test prędkości |
| `data/` | wyniki i plik historii |
| `HistoryActivity.java`, `HistoryAdapter.java` | ekran historii |
| `update/` | aktualizacje z wnętrza aplikacji |
| [`CHANGELOG.md`](CHANGELOG.md) | zmiany w każdej wersji, po angielsku; ten sam tekst aplikacja pokazuje przed aktualizacją i po niej |

Pierwsze polecenie uruchamia testy i Android Lint; GitHub Actions robi to samo przy każdej zmianie. Drugie wymaga podłączonego, odblokowanego telefonu albo emulatora z internetem i obraca też ekran w trakcie prawdziwego testu:

```sh
./gradlew testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest
```

Żeby wydać wersję, podnieś `versionName` i `versionCode` w `app/build.gradle`, opisz zmiany w `CHANGELOG.md`, scal i uruchom workflow **Release** w GitHub Actions.

## Status projektu

Aktywny. Znane ograniczenia:

- Interfejs jest tylko po angielsku.
- Na nowych telefonach instalację może zablokować Play Protect, bo aplikację zbudowano dla Androida 12.
- Na Androidzie od 5.0 do 7.1 aplikację sprawdzono tylko w testach automatycznych, nie na telefonie.
- Adres IP i maska podsieci pojawiają się tylko przy połączeniu przez Wi-Fi.
- Wersja 2.1 nie otwiera się na Androidzie 7.1 i starszym, a obrócenie telefonu w trakcie testu ją zamyka. Nowsze wersje nie mają tych problemów.

## Licencja

MIT, zobacz [LICENSE](LICENSE).
