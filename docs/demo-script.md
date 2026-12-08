# Ghidul demo-ului

Demo live de **6 minute**. Toată povestea se spune pe problema **two sum**, cu același cod trimis în toate cele trei variante, ca diferențele să vină doar din tipul de feedback. Partea de „Extra” se arată doar dacă rămâne timp sau la întrebări.

**Mesajul principal:** LeetCode spune doar „Wrong Answer”, iar un chat AI îți dă soluția. Asistentul nostru arată problema și dovada, dar lasă rezolvarea studentului. LLM-ul doar propune ipoteze, iar o observație ajunge la student numai dacă un contraexemplu rulat o confirmă.

## 1. Pregătire (cu 10 minute înainte)

1. Pornește Docker Desktop, apoi, în directorul proiectului:

    ```
    docker compose up --build
    ```

    Așteaptă până când http://localhost:5173 arată lista cu 20 de probleme.

2. În browser, **Ctrl+F5** pe http://localhost:5173, ca să se încarce ultima versiune.
3. Fă o trimitere de probă pe **altă** problemă (de exemplu „Unirea intervalelor”), ca Piston și LLM-ul să fie „încălzite”.
4. Deschide **trei taburi noi**. Fiecare tab are sesiunea lui; varianta dispare din adresă după încărcare.

    | Tab | Link |
    |---|---|
    | 1 – sistemul propus | `http://localhost:5173/problems/two-sum?mode=proposed&participant=DEMO` |
    | 2 – Baseline A | `http://localhost:5173/problems/two-sum?mode=baseline_a&participant=DEMO` |
    | 3 – Baseline B | `http://localhost:5173/problems/two-sum?mode=baseline_b&participant=DEMO` |

5. Deschide un terminal în proiect, gata pentru jurnal:

    ```
    docker compose exec postgres psql -U reviewer -d reviewer
    ```

    Interogările sunt în `scripts/demo_queries.sql` (secțiunea 4).
6. Ține acest fișier deschis alături: codul de lipit e în secțiunea 5.
7. Verifică internetul: fără el, LLM-ul nu răspunde (aplicația merge, dar doar cu rezultatele testelor).

**Porturi:** aplicația e la **5173**. Backend-ul e la 8080, sau la 8081 dacă ai setat `BACKEND_PORT=8081` în `.env`.

## 2. Desfășurarea (6 minute)

### 0:00-0:40 · Lista de probleme

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Deschide http://localhost:5173 | 20 de probleme, ordonate pe categorii | „20 de probleme clasice, 7 categorii, cu teste ascunse și soluție de referință.” |
| Filtrează „Grafuri”, apoi „Dificultate: Ușoară” | 3 probleme, apoi mesajul „Nicio problemă pentru filtrele alese.” | „Studentul alege ce exersează.” |
| Pune filtrele la loc („Toate”) | lista completă | |

### 0:40-1:00 · Ecranul problemei (tab 1)

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Treci în tab-ul 1 | enunțul, exemplele, constrângerile, editorul cu semnătura `two_sum`; în adresă **nu** mai apare `mode=` | „Varianta se alege din link și nu e afișată participantului la studiu.” |

### 1:00-1:50 · v1: soluție corectă, dar lentă

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Lipește **v1**, apasă „Trimite versiunea” | 12 din 14 teste trec; „Prea lent: la n = 10 000 depășește limita de 1000 ms”; tabelul de timpi și panta ≈ n² | „Timpii și panta vin din execuție, nu din LLM.” |
| Arată observația de **Eficiență** | dovada: „La n = 10 000 depășește limita de 1000 ms.” | „O observație de eficiență e confirmată doar de o măsurătoare.” |

### 1:50-3:00 · v2: regresie nouă, observație dovedită, indicii

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Lipește **v2**, „Trimite versiunea” | 11 din 14; panoul „Față de versiunea 1”: **Rezolvat** (`large-10000`, `large-100000`), **Regresie nouă** (`edge-same-value-twice`, `edge-half-target-once`, `edge-zeros`), **Rămas**: nimic | „Clasificarea e deterministă, din teste. LLM-ul nu decide ce s-a rezolvat.” |
| Arată observația **Caz limită** | linia 4 evidențiată în editor; dovada „pică pe …”, de obicei `nums = [3,3], target = 6` (obținut `[0,0]`, corect `[0,1]`) sau `nums = [3,2,4], target = 6` (obținut `[0,0]`, corect `[1,2]`); riscul; **Indiciu 1 · Orientare** | „LLM-ul a propus dovada, dar noi am rulat-o: codul studentului și soluția de referință dau rezultate diferite. Altfel, observația era eliminată.” |
| Apasă **„Mai mult ajutor”** o dată | apare **Indiciu 2 · Direcție** | „Nivelul arată cât din soluție dezvăluie indiciul. Studentul decide câte cere.” |
| Apasă **„Utilă”** | butonul rămâne apăsat | „Marcajul intră în jurnal și în contextul versiunii următoare.” |

### 3:00-3:30 · Aceeași greșeală, altă versiune

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Lipește **v2 cu comentariu** (bug-ul neschimbat), „Trimite versiunea” | observația, acum pe linia 5, pornește direct cu indiciile 1 și 2 deschise; nota „Aceeași problemă ca în versiunea anterioară: indiciile pe care le-ai deblocat rămân deschise.” | „Asistentul ține minte ce a cerut deja studentul.” |

### 3:30-4:10 · Soluția corectă, versiuni, terminare

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Lipește **soluția corectă**, „Trimite versiunea” | 14 din 14 teste trec; „Termină în limita de timp”; nicio observație | „Când totul trece, LLM-ul nu mai e apelat.” |
| Tab-ul **„Versiuni”**; la „Din” alege **v1** | diff-ul v1 → v4 și lista versiunilor cu câte teste trec | „Studentul își vede progresul.” |
| **„Am terminat”** → „Da, am terminat” | butonul „Trimite” se dezactivează; mesajul „Ai marcat problema ca terminată” | „Decizia de a încheia e a studentului.” |

### 4:10-4:40 · Baseline A, aceeași greșeală (tab 2)

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| În tab-ul 2 lipește **v2**, „Trimite versiunea” | doar „11 din 14 teste trec” și testele picate; fără observații, clasificare sau indicii | „Așa arată LeetCode: știi *că* ai greșit, dar nu *de ce*.” |

### 4:40-5:20 · Baseline B, aceeași greșeală (tab 3)

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| În tab-ul 3 lipește **v2**, „Trimite versiunea” | panoul „Asistent” cu un text lung care conține **codul corectat** | „Același model, întrebat simplu «ce e greșit aici?». Dă soluția, fără dovadă rulată și fără niveluri. Pe setul de reglare, a dat codul în 15 din 15 răspunsuri.” |

### 5:20-6:00 · Jurnalul (terminal)

| Fă | Ce trebuie să apară | Spune |
|---|---|---|
| Lipește interogarea **1** | ultimele sesiuni, cu varianta fiecăreia | „Varianta e ascunsă studentului, dar e în jurnal.” |
| Lipește interogarea **5** | pe variantă: trimiteri, apeluri LLM, cost și timp pe trimitere; Baseline A are 0 apeluri | „Costul e ~0,0005 $ pe trimitere.” |
| Lipește interogarea **3** sau **4** | observațiile confirmate/eliminate cu motivul; indiciile cu ora și coloana „păstrat din versiunea anterioară” | „Tot ce face studentul și tot ce propune LLM-ul se salvează pentru evaluare și studiu.” |

Încheiere (o frază): „Urmează evaluarea pe setul de test, care n-a fost atins, și studiul cu utilizatori, în care fiecare participant încearcă toate cele trei variante.”

## 3. Extra (doar dacă rămâne timp sau la întrebări)

| Ce arăți | Cum | Ce trebuie să apară |
|---|---|---|
| **Izolarea și robustețea** | în tab-ul 1, problemă nouă sau sesiune nouă, lipește **codul cu buclă infinită** (secțiunea 5) | pică doar `large-10000` (timeout) și `large-100000` (nerulat); celelalte 12 teste trec; răspuns în câteva secunde |
| **Accesul la rețea e blocat** | lipește **codul care accesează internetul** | toate testele pică cu „Temporary failure in name resolution” |
| **Eficiența confirmată de o eroare** | problema „Numărul de insule”, lipește **DFS-ul recursiv** | inputurile mari cad cu `RecursionError`; observația e confirmată de măsurătoare |
| **Promptul și răspunsul brut** | interogarea **7** | JSON-ul propus de LLM, înainte de verificare |
| **Exportul CSV** | în browser: `http://localhost:8081/api/export/llm_calls.csv` (8080 dacă n-ai schimbat portul) | se descarcă jurnalul; la fel `sessions`, `submissions`, `observations`, `hint_reveals`, `feedback` |
| **Ecran mic** | îngustează fereastra sub 1200 px | editorul în stânga, tab-urile „Enunț / Feedback / Versiuni” în dreapta |

## 4. Interogările pentru jurnal

Toate sunt în `scripts/demo_queries.sql`. Fiecare se uită la **ultima sesiune** a unei variante, deci nu trebuie copiat niciun id.

| # | Ce arată |
|---|---|
| 1 | ultimele sesiuni, cu varianta și numărul de versiuni |
| 2 | versiunile ultimei sesiuni propuse: teste, eficiență, starea LLM, durata |
| 3 | observațiile propuse de LLM: confirmate și eliminate, cu motivul |
| 4 | indiciile deblocate (cu ora și „păstrat din versiunea anterioară”) și marcajele |
| 5 | comparația celor 3 variante: apeluri LLM, cost și timp pe trimitere |
| 6 | apelurile LLM ale ultimei sesiuni propuse, pe scop |
| 7 | răspunsul brut al LLM-ului la ultimul apel |
| 8 | ce a primit studentul în Baseline B |

Interogarea 5 adună tot jurnalul, inclusiv testele de dezvoltare. Ca să arăți doar sesiunile de azi, adaugă `WHERE s.created_at::date = current_date` înainte de `GROUP BY`.

## 5. Codul de lipit

**v1**, corectă, dar lentă (O(n²)):

```python
def two_sum(nums: list[int], target: int) -> list[int]:
    for i in range(len(nums)):
        for j in range(i + 1, len(nums)):
            if nums[i] + nums[j] == target:
                return [i, j]
    return []
```

**v2**, rapidă, dar adaugă elementul înainte să caute complementul (pică pe `[3, 3]`):

```python
def two_sum(nums: list[int], target: int) -> list[int]:
    seen = {}
    for i, x in enumerate(nums):
        seen[x] = i
        if target - x in seen:
            return [seen[target - x], i]
    return []
```

**v2 cu comentariu**, același bug, mutat o linie mai jos:

```python
def two_sum(nums: list[int], target: int) -> list[int]:
    seen = {}
    for i, x in enumerate(nums):
        # retin pozitia
        seen[x] = i
        if target - x in seen:
            return [seen[target - x], i]
    return []
```

**Soluția corectă:**

```python
def two_sum(nums: list[int], target: int) -> list[int]:
    seen = {}
    for i, x in enumerate(nums):
        if target - x in seen:
            return [seen[target - x], i]
        seen[x] = i
    return []
```

**Extra: buclă infinită doar pe inputurile mari:**

```python
def two_sum(nums: list[int], target: int) -> list[int]:
    if len(nums) > 1000:
        while True:
            pass
    seen = {}
    for i, x in enumerate(nums):
        if target - x in seen:
            return [seen[target - x], i]
        seen[x] = i
    return []
```

**Extra: acces la internet:**

```python
import urllib.request


def two_sum(nums: list[int], target: int) -> list[int]:
    urllib.request.urlopen("http://example.com", timeout=3)
    return [0, 1]
```

**Extra: „Numărul de insule”, DFS recursiv** (cade cu `RecursionError` pe grila mare):

```python
def num_islands(grid: list[str]) -> int:
    rows, cols = len(grid), len(grid[0])
    seen = set()

    def explore(r, c):
        if r < 0 or r >= rows or c < 0 or c >= cols:
            return
        if grid[r][c] != "1" or (r, c) in seen:
            return
        seen.add((r, c))
        explore(r + 1, c)
        explore(r - 1, c)
        explore(r, c + 1)
        explore(r, c - 1)

    count = 0
    for r in range(rows):
        for c in range(cols):
            if grid[r][c] == "1" and (r, c) not in seen:
                count += 1
                explore(r, c)
    return count
```

## 6. Dacă ceva nu merge

| Situație | Ce faci |
|---|---|
| La v2 nu apare nicio observație | LLM-ul nu e determinist. Spune: „observațiile neconfirmate sunt eliminate, nu ajung la student” și arată testele picate cu `[3,3]` și `[3,2,4]`. Poți retrimite v2. |
| Apare „Asistentul nu a putut genera observații” | LLM-ul nu răspunde (internet sau cheie). Testele și clasificarea merg mai departe: arată-le și spune că sistemul se degradează la Baseline A, nu se blochează. |
| O trimitere durează mult | Normal 5-13 s cu LLM. Explică între timp ce se întâmplă: rulare izolată, apoi LLM, apoi verificarea prin contraexemplu. |
| Textul observației sau dovada e alta decât în ghid | Normal: formularea și testul ales ca dovadă vin de la LLM și diferă de la o rulare la alta. Tipul, linia și clasificarea rămân aceleași. |
| Pagina arată ciudat sau vechi | Ctrl+F5. |
| Nu merge deloc | `docker compose ps`; dacă un serviciu e oprit, `docker compose up -d`. |
