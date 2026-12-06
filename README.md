# Noir Kamera

Aparat na Androida, który robi zdjęcia jak kamera z lat 30. i 40.: głębokie czernie, jasne biele, dużo odcieni szarości pomiędzy, twarde światło i ziarno prawdziwej kliszy.

To nie jest filtr nakładany na gotowe zdjęcie. Aplikacja:

- **naprawdę naświetla matrycę jak stary aparat** (tryb **KLISZA**): czułość bierze się z wybranej kliszy (ISO 25, 100, 800…), a czas migawki ustawiasz sam (od 1/1000 do 1 s). Automatyka jest wyłączona. Przy długich czasach poruszone ujęcia są prawdziwe, nie symulowane. Światłomierz u góry pokazuje, czy kadr jest dobrze naświetlony;
- **przelicza światło tak jak emulsja**: każda klisza ma własną czułość na kolory (ortochromatyczna z 1927 r. prawie nie widzi czerwieni, a filtr czerwony z lat 40. robi czarne niebo), własną krzywą charakterystyczną (stopa → prosta → ramię), halację wokół świateł i ziarno zależne od gęstości;
- **używa AI** (ML Kit, działa w telefonie, bez internetu), żeby oddzielić postać od tła. Tło zapada się w ciemność jak w film noir, a twarz zostaje w świetle;
- **ma tryb B (Bulb)**: migawka otwarta, dopóki trzymasz spust. Aplikacja sumuje światło kolejnych klatek, więc nocą świecące punkty zostawiają smugi;
- **symuluje efekt Schwarzschilda**: przy naświetlaniu dłuższym niż 1/2 s stara emulsja traci czułość i rośnie kontrast, dokładnie jak prawdziwa klisza;
- **ma ciemnię**: gradację papieru 0–5, efekt krawędziowy wywoływacza i przeterminowaną kliszę (zadymienie, nierówna czułość);
- **ma obiektyw**: filtr dyfuzyjny („pończocha” z hollywoodzkich portretów), głębię ostrości z przysłoną f/1.4–f/16 i ręczną ostrość opartą na AI oraz wirujące rozmycie jak w Heliosie;
- **pokazuje wszystko na żywo** w podglądzie, a zdjęcie „wywołuje” w pełnej rozdzielczości tym samym procesem.

### Klisze kolorowe (do lat 70.)

Kolorowa klisza ma trzy warstwy (czułą na czerwień, zieleń i błękit), każdą z własną krzywą, z przesłuchem między warstwami, nieczystymi barwnikami i czerwoną halacją wokół świateł:

- **Dwubarwny 1929**: tylko czerwony i zielony rekord, świat w pomarańczach i turkusach.
- **Trójbarwny 1939**: druk barwnikowy, ogromne nasycenie, najgłębsza czerń, złocista skóra, bardzo drobne ziarno.
- **Odwracalny 1955**: legendarne czerwienie, stonowane błękity, wysoki kontrast.
- **Negatyw 1962**: miękki, przygaszony, zielonkawe cienie.
- **Wschodni 1971 (interpretacja)**: chłodny, turkusowo-zielony, wyraźne ziarno. Wzorowany na dzisiejszych reedycjach, nie na kartach technicznych z epoki.
- **Kinowy 1975 100T**: tylko 7–8 działek rozpiętości (twardy kontrast), soczyste czerwienie, chłodne zielenie, czerwona poświata wokół lamp.
- **Odbitka 1974**: świeża odbitka; starzenie (blaknięcie cyjanu i żółci, różowienie) to osobny suwak.

Kolorowe klisze mają **stały balans bieli**: dzienna pod żarówką daje pomarańczowe zdjęcia, a „T” w słońcu niebieskie, tak jak prawdziwa emulsja. Przytrzymaj nazwę kliszy, żeby wybrać ją z listy.

### Tryb PROCES KOLOROWY

Osobny tryb (przełącznik u góry ekranu), w którym kolor powstaje tak, jak w historycznych procesach: najpierw rejestracja (warstwy albo taśmy czułe na czerwień, zieleń i błękit), potem wywołanie (krzywe charakterystyczne w gęstości), barwniki z ich niechcianym pochłanianiem, a w negatywie jeszcze kopiowanie światłem R, G, B na taśmę pozytywową.

- **Autochrom 1907**: mozaika ziaren skrobi (pomarańczowe, zielone, fioletowe) i sadza w szczelinach, czarno-biała emulsja odwracalna, kolor addytywny.
- **Trójtaśmowy 1939**: pryzmat i trzy czarno-białe taśmy (czerwona i niebieska w bipaku, więc miększe), matryce, druk barwnikowy i czarny obraz kluczowy. Do tego regulowany błąd pasowania taśm.
- **Odwracalny 1938**: trzy cienkie warstwy bez sprzęgaczy, barwniki dodawane w wywołaniu, przezrocze o wysokiej gammie i bardzo głębokiej czerni.
- **Negatyw bez maski 1942**: sprzęgacze w emulsji, nieskorygowane niechciane pochłanianie barwników.
- **Negatyw z pomarańczową maską 1955**: barwne sprzęgacze kasują niechciane pochłanianie.
- **Odwracalny II 1961**: cieńsza emulsja, ostrzej, łagodniejsza gradacja, lepsze pastele, ISO 25.
- **Negatyw kinowy 1962**: nowa generacja negatywu i taśmy kopiowej, lepsze barwy, mniejsze ziarno.
- **Negatyw + papier 1963**: rodzinne odbitki z lat 60. na kolorowym papierze (niższa głębia czerni, blaknięcie w czerwień).
- **Błyskawiczny 1963**: dyfuzja barwników-wywoływaczy na arkusz odbiorczy, miękko, niski kontrast, biały margines odbitki odrywanej.
- **Odwracalny E-4 1966**: przezrocze ze sprzęgaczami, chłodne, z wyraźniejszym ziarnem.
- **Negatyw z maską i DIR 1974**: efekt międzywarstwowy, większe nasycenie.

W Ustawieniach, w sekcji LABORATORIUM: światła kopiarki R/G/B w punktach (1 punkt = 0,025 log E, 12 punktów = 1 przysłona), czas wywołania, pasowanie taśm i wyblaknięcie barwników.

### Optyka i filtry

- **Filtry korekcyjne** zmieniają barwę i zabierają światło: 80A (−2 EV), 80B (−1⅔ EV), 85B (−⅔ EV), 81A (−⅓ EV). W trybie KLISZA trzeba to nadrobić czasem naświetlania, a światłomierz uwzględnia filtr.
- **Aberracja chromatyczna**, **odblaski** (mgiełka i światło spoza kadru) oraz **duchy**, czyli odbicia jasnych źródeł.
- **Color crossover** w procesach: każda warstwa ma własne nachylenie krzywej, więc dominanta w cieniach i światłach jest inna.
- **Starzenie** to osobna opcja dla klisz i procesów. Domyślnie wszystko jest świeże.

### Lampy błyskowe z epoki

Dioda telefonu naprawdę błyska, a aplikacja porównuje kadr z błyskiem i bez niego. Wie więc, ile światła dała lampa w każdym miejscu kadru, i przerabia je na lampę z wybranej epoki: z inną barwą i siłą, ostrzejszym spadkiem światła z odległością (tło zapada się w czerń), twardym cieniem za postacią i zgaszonym światłem zastanym.

- **Proszek magnezjowy (do ok. 1930)**: ogromny, szeroki błysk z góry, miękkie cienie, dym.
- **Żarówka błyskowa (1930–60)**: lampa prasowa na bocznym ramieniu. Przezroczysta (3800 K) do czarno-białej, niebieska do kolorowej.
- **Flesz elektronowy (1955–75)**: zimny, krótki błysk, cień tuż pod postacią, ładowanie między zdjęciami.
- **Kostka błyskowa (1965–75)**: 4 zdjęcia na kostkę, płaskie światło, szybki spadek.

Dotknij napisu ⚡, żeby zmienić lampę, albo przytrzymaj, żeby wybrać ją z listy.

### Jak prawdziwy aparat

- **Rolka** 12/24/36 klatek. Zdjęć nie widać, dopóki nie wywołasz całej rolki. Kliszy nie zmienisz w połowie rolki. Stan rolki przetrwa zamknięcie aplikacji.
- **Ręczny naciąg filmu**: po każdym zdjęciu spust jest zablokowany, dopóki nie naciągniesz filmu (słychać zapadkę).
- **Wielokrotna ekspozycja**: spust bez naciągania naświetla tę samą klatkę jeszcze raz. Światło się sumuje jak na emulsji.
- **Wizjer z matówką**: faktura szkła, klin ostrości w środku (połówki schodzą się przy trafionej ostrości) i migoczący pierścień mikropryzmatów.
- **Dźwięk migawki szczelinowej**: dwie kurtyny „klak… klak” rozdzielone prawdziwym czasem naświetlania.
- **Ramka negatywu**: czarny brzeg, perforacja i numer klatki na odbitce (opcja).

## Instalacja na telefonie

1. Na telefonie otwórz: **Releases → najnowsza wersja → `NoirKamera.apk`**
   (bezpośredni link: `https://github.com/rirmowy-droid/noir-kamera/releases/latest/download/NoirKamera.apk`).
2. Pozwól przeglądarce instalować aplikacje z nieznanych źródeł (Android sam o to zapyta).
3. Zainstaluj i zezwól na dostęp do aparatu.

Każda zmiana w kodzie wysłana na GitHub sama buduje nową wersję (zakładka **Actions**).
Uwaga: każda wersja jest podpisana innym, tymczasowym kluczem. Przed instalacją nowej wersji odinstaluj starą (zdjęcia w Galerii zostają).

## Obsługa

- **Dotknij nazwy kliszy** u góry, żeby ją zmienić.
- **Tryb AUTO / KLISZA**: w trybie KLISZA ustawiasz czas migawki (dotknięcie: krótszy/dłuższy po kolei, przytrzymanie: w drugą stronę) i ISO.
- **Ustawienia**: kontrast, ziarno, poświata, winieta, korekta ekspozycji, wywołanie push/pull, siła AI i efekt starej taśmy.
- Zdjęcia trafiają do **Galeria → Pictures/NoirKamera**.

Najlepszy efekt daje **jedno twarde źródło światła z boku** (lampa, latarka, słońce przez żaluzje) i brak doświetlenia z drugiej strony.

## Budowa

- `Shaders.kt`: cała „chemia” kliszy (GLSL na karcie graficznej)
- `FilmStock.kt`: definicje klisz, które łatwo zmieniać i dodawać
- `NoirRenderer.kt`: podgląd na żywo i wywołanie pełnej rozdzielczości
- `MainActivity.kt`: kamera (CameraX + ręczne sterowanie Camera2), AI, interfejs

Wymaga Androida 10 lub nowszego.
