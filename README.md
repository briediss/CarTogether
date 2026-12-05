# CarTogether

„CarTogether“ - kelionių dalijimosi internetinė sistema, skirta padėti naudotojams ieškoti bendrakeleivių, skelbti keliones, rezervuoti vietas ir sumažinti kelionių išlaidas.

Sistema sukurta pagal SaaS principus ir palaiko kelis atskirus klientus (angl. *tenants*). Kiekvieno kliento duomenys ir nustatymai yra atskirti, o naudotojų teisės valdomos pagal jų roles.

## 1. Projekto funkcionalumas

Pagrindinės sistemos funkcijos:

- Naudotojų registracija, prisijungimas ir atsijungimas.
- Naudotojų rolių (`USER` ir `ADMIN`) valdymas.
- Kelionių paskelbimas, peržiūra ir atšaukimas.
- Kelionių paieška pagal išvykimo ir atvykimo miestus, laiką bei adresus.
- Kelionių filtravimas pagal laisvas vietas ir leidžiamą maršruto nukrypimą.
- Lietuvos miestų ir adresų paieška naudojant „Geoapify“.
- Automatinis maršruto atstumo apskaičiavimas naudojant OSRM.
- Kelionės kainos apskaičiavimas pagal atstumą, degalų sąnaudas ir kainą.
- Laisvų vietų rezervavimas, rezervacijų peržiūra ir atšaukimas.
- Rezervavimo konfliktų ir klaidų apdorojimas.
- Skirtingų klientų duomenų ir nustatymų atskyrimas.
- Apsauga nuo perteklinių rezervacijų, kai kelios užklausos vykdomos vienu metu.

## 2. Naudojamos technologijos

- **Java 21** – programavimo kalba.
- **Spring Boot 4** – serverio programos kūrimas.
- **Spring Security** – prisijungimas, autentifikavimas ir naudotojų teisės.
- **Spring Data JPA / Hibernate** – duomenų bazės operacijos.
- **PostgreSQL 17** – duomenų saugojimas.
- **Spring Session JDBC** – prisijungimo sesijų saugojimas duomenų bazėje.
- **Docker ir Docker Compose** – programos ir duomenų bazės paleidimas konteineriuose.
- **Maven** – projekto priklausomybių ir testų valdymas.
- **HTML, CSS, JavaScript** – naudotojo sąsaja.
- **Geoapify API** – miestų ir adresų paieška.
- **OSRM API** – maršrutų ir atstumų apskaičiavimas.
- **JUnit 5 ir Mockito** – automatinis testavimas.

## 3. Sistemos paleidimas

### 3.1. Reikalingos priemonės

- Docker Desktop.
- Git.
- Interneto ryšys išorinėms paslaugoms pasiekti.
- JDK 21, jeigu testai paleidžiami tiesiogiai per Maven.

### 3.2. Projekto atsisiuntimas

```bash
git clone https://github.com/briediss/CarTogether.git
cd CarTogether
```

### 3.3. Konfigūracija

Projekto pagrindiniame aplanke reikia sukurti `.env` failą ir nurodyti PostgreSQL slaptažodį bei „Geoapify“ API raktą:

```env
POSTGRES_PASSWORD=jusu_slaptazodis
GEOAPIFY_API_KEY=jusu_api_raktas
```

Maršrutų skaičiavimui pagal numatytuosius nustatymus naudojama viešoji OSRM paslauga.

### 3.4. Programos paleidimas

Windows terminale arba IntelliJ IDEA terminale vykdykite:

```powershell
docker compose up --build -d
```

Ši komanda paleidžia du konteinerius:

- `cartogether-app` – Spring Boot programą.
- `cartogether-postgres` – PostgreSQL duomenų bazę.

Paleidus programą, naršyklėje atidarykite:

http://localhost:8080

### 3.5. Naudingos Docker komandos

Konteinerių būsenos patikrinimas:

```powershell
docker compose ps
```

Programos žurnalų peržiūra:

```powershell
docker compose logs app --tail=50
```

Programos sustabdymas:

```powershell
docker compose down
```

Duomenų bazės duomenys išsaugomi Docker tome, todėl konteinerius paleidus iš naujo jie išlieka.

## 4. Naudotojai, rolės ir klientų atskyrimas

Sistema palaiko dvi naudotojų roles:

| Rolė | Galimybės |
|---|---|
| `USER` | Ieškoti, skelbti ir rezervuoti keliones, valdyti savo rezervacijas |
| `ADMIN` | Naudotis įprastomis funkcijomis ir keisti savo kliento nustatymus |

Kiekvienas naudotojas priklauso konkrečiam klientui, kuris identifikuojamas pagal `tenantId`.

Klientas nustatomas serveryje pagal prisijungusį naudotoją. Duomenų bazės užklausose tikrinamas `tenantId`, todėl vieno kliento naudotojai negali pasiekti kito kliento kelionių ir rezervacijų.

Kiekvienam klientui taip pat saugomas atskiras `maxDetourMinutes` nustatymas, apibrėžiantis didžiausią leidžiamą maršruto nukrypimą minutėmis. Šį nustatymą gali keisti tik administratorius.

### Demonstracinės paskyros

Paruoštoje demonstracinėje duomenų bazėje naudojamos šios paskyros:

| Naudotojas | Klientas | Rolė |
|---|---|---|
| `titas@example.com` | 1 | `ADMIN` |
| `titas@t` | 1 | `USER` |
| `tomas@example.com` | 2 | `USER` |

Šios paskyros naudojamos rolių ir klientų duomenų izoliavimo demonstracijai. Naujoje tuščioje duomenų bazėje jos automatiškai nesukuriamos.

Dabartinėje registracijos realizacijoje nauji naudotojai priskiriami pirmajam klientui.

## 5. Pagrindiniai API adresai

Sistema naudoja REST API. Daugumai užklausų reikalingas prisijungimas, o duomenis keičiančioms užklausoms naudojama CSRF apsauga.

| Metodas | API adresas | Paskirtis |
|---|---|---|
| `POST` | `/api/auth/register` | Naudotojo registracija |
| `GET` | `/api/auth/me` | Prisijungusio naudotojo informacija |
| `GET` | `/api/auth/csrf` | CSRF žetono gavimas |
| `GET` | `/api/locations/cities` | Miestų paieška |
| `GET` | `/api/locations/search` | Adresų paieška |
| `GET` | `/api/routes/distance` | Maršruto atstumo apskaičiavimas |
| `GET` | `/api/trips/search` | Kelionių paieška |
| `POST` | `/api/trips` | Kelionės paskelbimas |
| `GET` | `/api/trips/mine` | Naudotojo paskelbtos kelionės |
| `PATCH` | `/api/trips/{tripId}/cancel` | Kelionės atšaukimas |
| `POST` | `/api/bookings?tripId=...` | Vietos rezervavimas |
| `GET` | `/api/bookings` | Naudotojo rezervacijos |
| `PATCH` | `/api/bookings/{bookingId}/cancel` | Rezervacijos atšaukimas |
| `GET` | `/api/tenant-settings` | Kliento nustatymų peržiūra |
| `PATCH` | `/api/tenant-settings?maxDetourMinutes=15` | Kliento nustatymų keitimas |

## 6. Kokybės atributas - patikimumas

Pagrindinis pasirinktas sistemos kokybės atributas yra **patikimumas**.

Svarbiausias tikslas - užtikrinti, kad kelionės paskutinė laisva vieta nebūtų rezervuota daugiau nei vieną kartą, net jei kelios užklausos pateikiamos vienu metu.

Šiam tikslui naudojami:

- Duomenų bazės transakcijos su `@Transactional`.
- Atominis laisvų vietų skaičiaus mažinimas per `TripRepository`.
- Rezervavimo konfliktų apdorojimas `BookingService`.
- Integraciniai ir lygiagrečių užklausų testai.

### 6.1. Lygiagrečių rezervacijų bandymas

Bandymui naudojamas `BookingConcurrencyIT` testas.

Bandymo sąlygos:

- Viena kelionė su viena laisva vieta.
- 50 vienu metu vykdomų rezervavimo bandymų.
- PostgreSQL duomenų bazė.
- Tikrinamas laisvų vietų ir sukurtų rezervacijų skaičius.

Sėkmės kriterijai:

| Rodiklis | Tikėtinas rezultatas |
|---|---:|
| Rezervavimo bandymai | 50 |
| Sėkmingos rezervacijos | 1 |
| Atmestos rezervacijos | 49 |
| Likusios laisvos vietos | 0 |
| Sukurtos aktyvios rezervacijos | 1 |

Bandymo metu patikrinama, kad sistema neleidžia rezervuoti daugiau vietų, negu jų yra.

### 6.2. Bandymo paleidimas

Bandymui naudojama atskira PostgreSQL duomenų bazė:

`cartogether_concurrency_test`

Jeigu jos dar nėra, ją galima sukurti:

```powershell
docker compose exec postgres psql -U cartogether -d cartogether -c "CREATE DATABASE cartogether_concurrency_test;"
```

Prieš paleidžiant testą Windows PowerShell terminale reikia nustatyti `POSTGRES_PASSWORD` aplinkos kintamąjį. Galima naudoti tą pačią reikšmę, kuri nurodyta vietiniame `.env` faile:

```powershell
$env:POSTGRES_PASSWORD = ((Get-Content .env | Where-Object { $_ -match '^POSTGRES_PASSWORD=' } | Select-Object -First 1) -replace '^POSTGRES_PASSWORD=', '').Trim().Trim('"').Trim("'")
```

Tada vykdykite:

```powershell
.\mvnw.cmd -Dtest=BookingConcurrencyIT test
```

Bandymas naudoja atskirą testavimo duomenų bazę, todėl nepakeičia pagrindinių demonstracinių kelionių.

## 7. Automatinis testavimas

Visus įprastus automatinius testus galima paleisti komanda:

```powershell
.\mvnw.cmd clean test
```

Testuojamos šios sistemos dalys:

- Kelionių paieška ir filtravimas.
- Rezervavimo logika.
- Rezervacijų atšaukimas.
- Skirtingų klientų duomenų izoliavimas.
- Naudotojų rolių ir prieigos apribojimai.
- Klientų nustatymai.
- Maršruto nukrypimo apskaičiavimas.
- Lygiagrečių rezervacijų apdorojimas.

Sėkmingai įvykdžius testus, Maven pateikia pranešimą `BUILD SUCCESS`.

## 8. SaaS architektūra

Sistema veikia kaip keliems klientams skirta internetinė paslauga.

Pagrindiniai jos principai:

- Keli klientai naudojasi ta pačia programos ir duomenų bazės infrastruktūra.
- Kiekvieno kliento duomenys atskiriami naudojant `tenantId`.
- Prieigos teisės tikrinamos Spring Boot serveryje.
- Skirtingi klientai gali turėti atskirus maršruto nukrypimo nustatymus.
- Programos ir duomenų bazės konfigūracija perduodama per aplinkos kintamuosius.
- Sistema paleidžiama Docker konteineriuose.
- Prisijungimo sesijos saugomos PostgreSQL naudojant Spring Session JDBC.

Sesijų saugojimas duomenų bazėje leidžia išlaikyti prisijungimą perkrovus Spring Boot programos konteinerį.

## 9. Projekto struktūra

Pagrindiniai projekto komponentai:

- `controller` – HTTP užklausų priėmimas ir REST API.
- `service` – sistemos verslo logika.
- `repository` – darbas su duomenų baze.
- `model` – duomenų bazės esybės.
- `dto` – API duomenų perdavimo objektai.
- `config` – sistemos saugumo ir kiti konfigūracijos nustatymai.
- `src/main/resources/static` – HTML, CSS ir JavaScript naudotojo sąsaja.
- `src/test` – vienetiniai ir integraciniai testai.

## 10. Architektūros dokumentas

[III etapo architektūros dokumentas](docs/architektura.pdf)

Dokumente aprašyta sistemos architektūra, projektavimo sprendimai,
patikimumo bandymas, SaaS veikimas, pokyčiai nuo I etapo
ir AI panaudojimas.