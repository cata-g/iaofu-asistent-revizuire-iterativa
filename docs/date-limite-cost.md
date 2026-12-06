# Date, limite, cost și corectarea rezultatelor

Acest document acoperă ultima cerință comună a cursului: proveniența și dreptul de folosire a datelor, limitele, costul estimat al apelurilor și modul în care se corectează sau se anulează un rezultat. Secțiunile pot fi preluate în raport.

Punctele marcate **[de confirmat]** sunt afirmații pe care echipa trebuie să le verifice înainte de raport.

## 1. Proveniența și dreptul de folosire a datelor

### Problemele și lanțurile de versiuni

| Ce | Câte | Sursa |
|---|---|---|
| Probleme (enunț, exemple, constrângeri, soluție de referință, teste, termeni interziși) | 20 | scrise de Claude, la cererea echipei (27 noiembrie 2026) |
| Versiuni intenționat greșite (`chain/v1-v3.py`) | 60 | idem |
| Observații de referință (`chain.json`), adică cheia de răspuns a evaluării | 61 | idem |

- Sunt probleme clasice de algoritmică (tip LeetCode: two sum, paranteze echilibrate, număr de insule etc.), dar **enunțurile, testele și soluțiile sunt scrise pentru acest proiect**. Niciun text nu e copiat de pe LeetCode sau din altă sursă; ideile de problemă sunt comune și nu sunt protejate ca atare.
- Testele mari sunt generate de cod (`inputs.py`), cu seed fix, deci sunt reproductibile.
- Fiecare problemă e verificată automat cu `scripts/check_problem.py`: referința trece toate testele, iar fiecare versiune din lanț pică exact testele așteptate.
- **Dreptul de folosire:** textele sunt produse pentru proiect și se folosesc doar în cadrul cursului. **[de confirmat]** Termenii Anthropic în vigoare privind drepturile asupra conținutului generat.
- **Limită:** sistemul evaluat folosește tot un model Claude, deci datele și modelul sunt din aceeași familie, iar evaluarea poate fi favorabilă sistemului (secțiunea 3).

### Datele din studiul cu utilizatori

Ce se salvează, pentru fiecare participant (F19):

- codul fiecărei versiuni, rezultatele testelor și clasificarea;
- observațiile confirmate și cele eliminate;
- nivelurile de indiciu deblocate, cu momentul;
- marcajele „utilă” / „falsă”;
- pentru fiecare apel LLM: promptul complet, răspunsul, tokenii și costul.

Măsuri:

- Participantul e identificat doar printr-un cod (`P1`, `P2`, …), dat de `study_links.py`. Nu se salvează nume, e-mail sau alte date personale.
- **Codul participantului este trimis la API-ul Anthropic** (în variantele `proposed` și `baseline_b`), împreună cu enunțul și rezultatele testelor. Identificatorul participantului (`P3`) nu e trimis. Participanții trebuie informați despre asta în acord și rugați să nu scrie date personale în cod sau în comentarii. **[de confirmat]** Politica Anthropic în vigoare privind păstrarea datelor trimise prin API.
- Rezultatele raportate sunt agregate pe variantă. Citatele din notițe se anonimizează.

**Ștergerea datelor unui participant**, la cerere. Tabelele nu au ștergere în cascadă, deci ordinea contează. Înlocuiți `P3` cu codul participantului:

```sql
BEGIN;
\set p '''P3'''
DELETE FROM feedback    WHERE observation_id IN (SELECT o.id FROM observation o JOIN submission s ON o.submission_id = s.id JOIN session se ON s.session_id = se.id WHERE se.participant_id = :p);
DELETE FROM hint_reveal WHERE observation_id IN (SELECT o.id FROM observation o JOIN submission s ON o.submission_id = s.id JOIN session se ON s.session_id = se.id WHERE se.participant_id = :p);
DELETE FROM observation WHERE submission_id IN (SELECT s.id FROM submission s JOIN session se ON s.session_id = se.id WHERE se.participant_id = :p);
DELETE FROM llm_call    WHERE submission_id IN (SELECT s.id FROM submission s JOIN session se ON s.session_id = se.id WHERE se.participant_id = :p);
DELETE FROM submission  WHERE session_id IN (SELECT id FROM session WHERE participant_id = :p);
DELETE FROM session     WHERE participant_id = :p;
COMMIT;
```

Se rulează cu `docker compose exec -T postgres psql -U reviewer -d reviewer`. Exporturile CSV făcute înainte trebuie șterse sau regenerate separat.

## 2. Costul

### Modelul și prețul

- Model: `claude-haiku-5-5`, thinking adaptiv la effort `low`, aceleași setări în `proposed` și `baseline_b`.
- Preț: 0,10 $ per milion de tokeni de intrare și 0,50 $ per milion de tokeni de ieșire (configurabil prin `LLM_INPUT_USD_PER_MTOK` și `LLM_OUTPUT_USD_PER_MTOK`).

### Când se apelează modelul

| Variantă | Apeluri per trimitere |
|---|---|
| `baseline_a` | niciunul |
| `baseline_b` | 1 (cel mult 4 000 de tokeni de ieșire) |
| `proposed` | 1 pentru observații; +1 dacă răspunsul e invalid (N3); +1-2 pentru fiecare observație ale cărei indicii trebuie rescrise de filtrul anti-scurgere |

Modelul **nu** e apelat când toate testele trec, în nicio variantă, nici în `proposed` când codul nu rulează (eroare de sintaxă).

### Cost măsurat

- O trimitere în `proposed`: 2 203 tokeni de intrare și 768 de ieșire, adică **0,0006 $** (măsurat pe two sum v2). În medie, între 0,0005 $ și 0,0006 $.
- O rulare completă a evaluării pe setul de reglare (5 probleme × 3 versiuni × 3 variante): **0,015-0,016 $** (două rulări, 7 noiembrie și 5 decembrie).

### Estimarea pentru tot proiectul

| Activitate | Calcul | Cost estimat |
|---|---|---|
| O rulare pe setul de reglare | măsurat | 0,016 $ |
| Setul de test, 3 rulări | 45 de versiuni × 2 variante cu LLM × 3 rulări × 0,0006 $ | 0,16 $ |
| Studiul cu utilizatori | 6 participanți × 2 probleme cu LLM × ~5 trimiteri × 0,0006 $ | 0,04 $ |
| Dezvoltare, reglare, demo | estimare | < 1 $ |
| **Total** | | **< 2 $** |

### Controlul costului

- Fiecare apel e jurnalizat în `llm_call`, cu tokenii, costul și durata (N4), și se exportă cu `GET /api/export/llm_calls.csv`.
- `LLM_BUDGET_USD` (implicit 1,00 $) oprește apelurile când suma din `llm_call` îl atinge; după aceea studentul vede doar rezultatele testelor. **Plafonul e cumulat** pe toată baza de date, nu pe rulare: înainte de evaluarea finală și de studiu, verificați cât s-a cheltuit și ridicați plafonul dacă e nevoie.

## 3. Limitele

**Date și evaluare**

- **Date și model din aceeași familie.** Problemele și cheia de răspuns sunt scrise de Claude, iar sistemul folosește Claude. Atenuare: setul de test nu a fost folosit la reglarea promptului.
- **Eșantion mic.** 46 de observații de referință pe setul de test; o observație înseamnă ~2 puncte procentuale. Raportăm numărul și intervalul de încredere (Wilson, orientativ: observațiile din aceeași problemă nu sunt independente).
- **Variație între rulări.** Pe aceleași lanțuri, precizia a fost 0,81 la o rulare și 0,73 la alta. Modelul nu acceptă temperatură fixată, deci reproductibilitatea vine din răspunsurile salvate (`responses.jsonl`), nu din rerulare.
- **Granița `correctness` / `edge_case` e subiectivă.** De aceea raportăm și metricile „lenient”, care le consideră același tip.
- **Baseline B se etichetează manual**, pentru că răspunde în text liber; etichetarea depinde de evaluator.
- **Studiul e mic** (4-6 participanți, colegi de master): concluziile sunt exploratorii, fără valoare statistică.

**Sistem**

- **Verificatorul confirmă eroarea, nu explicația.** Un contraexemplu arată că, pe acel input, codul greșește; nu verifică linia, riscul sau indiciile.
- **Eficiența e verificată grosier:** orice timeout pe un input mare confirmă orice observație de eficiență.
- **Filtrul anti-scurgere e lexical:** prinde termenii interziși și formele lor, nu și parafrazele; nivelul 3 nu e verificat.
- **Memoria acoperă doar versiunea anterioară**, iar respectarea ei (nu repeta o observație marcată ca falsă) depinde de model.
- **Timpii depind de mașină.** Pe procesoarele Apple Silicon, Piston rulează emulat (imaginea e doar `amd64`), deci limitele de timp se pot comporta diferit. Evaluarea finală trebuie rulată pe o singură mașină, notată în raport.
- **Domeniu restrâns:** doar Python, doar cele 20 de probleme predefinite, fără autentificare.

## 4. Corectarea și anularea unui rezultat

### Ce poate face studentul în aplicație

| Situație | Ce face studentul | Efect |
|---|---|---|
| O observație i se pare greșită | o marchează „Falsă” | marcajul se salvează; la versiunea următoare, modelul e rugat să nu o repete fără o dovadă nouă |
| S-a răzgândit asupra unui marcaj | apasă celălalt buton | contează ultimul marcaj; toate rămân în jurnal |
| Nu vrea o observație | o ignoră | nimic nu e aplicat automat |
| Nu vrea mai mult ajutor | nu apasă „Mai mult ajutor” | implicit vede doar nivelul 1 |
| Vrea să verifice o observație | se uită la dovadă | fiecare observație arată inputul, rezultatul lui și rezultatul corect |
| A greșit o versiune | trimite o versiune nouă | versiunile nu se șterg; diff-ul dintre oricare două se vede în istoric |
| LLM-ul nu răspunde sau depășește bugetul | nimic | aplicația arată doar rezultatele testelor (N3) |

Garanții de bază:

- **Asistentul nu modifică niciodată codul.** Orice schimbare o face studentul.
- **O observație ajunge la student doar dacă un contraexemplu rulat o confirmă**, deci o afirmație falsă de tipul „codul greșește pe X” e eliminată înainte să fie afișată.
- **Clasificarea rezolvat / regresie / rămas e deterministă**, calculată din teste, nu din LLM.

### Ce nu se poate anula

- **„Am terminat”**: aplicația cere confirmare, dar după confirmare sesiunea nu mai poate fi redeschisă.
- **O trimitere**: nu se poate retrage; se corectează doar printr-o versiune nouă.
- **O observație afișată**: nu se poate ascunde; marcajul „Falsă” o semnalează, dar cardul rămâne vizibil.

### Ce poate corecta echipa

| Problemă | Corectare |
|---|---|
| Un test sau o soluție de referință greșită | se corectează în `problem.json` / `reference.py`, apoi se rulează `check_problem.py` |
| O observație de referință greșită în cheia de răspuns | se corectează în `chain.json`; metricile se recalculează cu `run_eval.py --reanalyse`, fără apeluri LLM noi |
| Un indiciu care dezvăluie soluția | se adaugă termenul în `forbiddenTerms` din `problem.json` |
| O eroare a sistemului în evaluare | se analizează în `errors.csv`, cu coloanele de confirmare manuală |
| Datele unui participant | se șterg cu interogarea din secțiunea 1 |
| Cheltuieli neașteptate | `LLM_BUDGET_USD` oprește apelurile; `llm_call` arată fiecare cost |
