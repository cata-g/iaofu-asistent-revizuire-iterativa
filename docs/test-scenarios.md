# Scenarii de test de acceptare

Scenariile verifică aplicația față de cerințele din [PRD](PRD.md): fluxul de lucru (§5), deciziile lăsate utilizatorului (§3), cerințele funcționale F1-F19 și cele nefuncționale N1-N5. Fiecare scenariu se rulează în aplicația pornită cu `docker compose up --build`, în browser (Playwright), pe problema **two sum** dacă nu se spune altfel.

Coloana **Verdict** o completează evaluatorul: ✅ îndeplinit, ⚠️ parțial, ❌ neîndeplinit.

Nu intră aici evaluarea automată (PRD 10.1) și studiul cu utilizatori (PRD 10.2): sunt activități de analiză, nu funcții ale aplicației.

Codul folosit în scenarii (lanțul two sum din `problems/two-sum/chain/`):

- **v1:** două bucle, corectă, O(n²).
- **v2:** dicționar, dar adaugă elementul înainte să caute complementul; pică pe `[3, 3]`.
- **corect:** dicționar, cu căutarea complementului înaintea adăugării.

## A. Pornire și probleme

| ID | Cerință | Pași | Rezultat așteptat | Verdict |
|---|---|---|---|---|
| T01 | N5 | `docker compose up --build` pe un repo proaspăt; deschide http://localhost:5173 | Toate serviciile pornesc (piston, postgres, backend, frontend); lista de probleme apare | |
| T02 | F1 | Pe lista de probleme: filtrează după fiecare categorie, apoi după dificultate, apoi combinat | Lista are 20 de probleme în 7 categorii; fiecare filtru arată doar problemele potrivite; o combinație fără rezultate afișează un mesaj | |
| T03 | F2 | Deschide two sum | Se văd enunțul, exemplele, constrângerile, limita de timp și semnătura funcției în editor | |
| T04 | F3 | Urmărește traficul de rețea pe tot fluxul (listă, problemă, trimiteri, istoric) | Niciun răspuns nu conține soluția de referință, testele ascunse, generatorul de inputuri sau termenii interziși | |

## B. Execuție și teste

| ID | Cerință | Pași | Rezultat așteptat | Verdict |
|---|---|---|---|---|
| T05 | F4 | Trimite soluția corectă | Rulează pe testele de bază, pe cazurile limită și pe inputurile mari; toate trec | |
| T06 | F5 | Trimite v2 | Pentru fiecare test picat se văd inputul, rezultatul așteptat și cel obținut | |
| T07 | F6 | Trimite v1 | Tabelul de timpi pe n = 10², 10³, 10⁴, 10⁵; panta ≈ n²; „prea lent” la n = 10⁴ | |
| T08 | F7, N1 | Trimite un cod care intră în buclă infinită doar pe inputuri mari | Doar testele afectate pică cu timeout, celelalte rulează normal; răspunsul vine în sub 30 s | |
| T09 | N2 | Trimite un cod care încearcă să acceseze internetul | Accesul e blocat (eroare de rețea); aplicația nu e afectată | |
| T10 | N1 | Pe toate trimiterile din scenarii | Niciun răspuns nu depășește 30 s | |

## C. Versiuni

| ID | Cerință | Pași | Rezultat așteptat | Verdict |
|---|---|---|---|---|
| T11 | F8 | Trimite v1, apoi v2, apoi soluția corectă | Fiecare trimitere devine o versiune nouă: v1, v2, v3 | |
| T12 | F9 | După v2 | Clasificarea față de v1: **rezolvat** (inputurile mari), **regresie nouă** (cazurile cu valori egale), **rămas**; determinist, din teste | |
| T13 | F10 | Tab-ul „Versiuni”: alege două versiuni oarecare | Diff vizual între ele; lista versiunilor cu câte teste trec | |

## D. Observații și indicii (sistemul propus)

| ID | Cerință | Pași | Rezultat așteptat | Verdict |
|---|---|---|---|---|
| T14 | F11, F13 | După v2 | 1-3 observații; fiecare are tipul (corectitudine / caz limită / eficiență), linia (evidențiată în editor), dovada („pică pe …”, obținut, corect), riscul și indiciul de nivel 1 | |
| T15 | F12 | După v1 și v2; apoi exportul `observations.csv` | Observațiile afișate sunt confirmate de un contraexemplu rulat (rezultatele diferă) sau de o măsurătoare; propunerile neconfirmate nu apar, dar sunt în jurnal, cu motivul | |
| T16 | F15, §3 | Pe o observație: „Mai mult ajutor” de două ori | Implicit doar nivelul 1; apoi nivelul 2, apoi 3; după nivelul 3 butonul dispare. Studentul decide câte niveluri cere | |
| T17 | F16, O3 | Indiciile de nivel 1-2 afișate în scenarii, verificate cu termenii interziși ai problemei | Niciun indiciu de nivel 1-2 nu conține un termen interzis (nu numește tehnica) | |
| T18 | F14, §3 | Marchează o observație „Utilă”, apoi schimbă în „Falsă” | Marcajul se salvează și se poate schimba | |
| T19 | §3 | După fiecare trimitere, compară codul din editor | Asistentul nu modifică niciodată codul studentului | |

## E. Variante de comparație

| ID | Cerință | Pași | Rezultat așteptat | Verdict |
|---|---|---|---|---|
| T20 | F17 (A) | Deschide two sum cu `?mode=baseline_a`, trimite v2 | Doar rezultatele testelor; fără observații, clasificare sau mesaj LLM | |
| T21 | F17 (B) | Deschide two sum cu `?mode=baseline_b`, trimite v2 | Rezultatele testelor plus răspunsul liber al LLM-ului; fără clasificare, verificare sau niveluri | |
| T22 | F18 | Deschide un link de studiu `?mode=…&participant=…` | Varianta și participantul dispar din bara de adrese și nu apar nicăieri în pagină sau în răspunsurile API | |

## F. Control, jurnal, robustețe

| ID | Cerință | Pași | Rezultat așteptat | Verdict |
|---|---|---|---|---|
| T23 | §3, §5 pas 6 | „Am terminat” → „Nu încă”, apoi „Am terminat” → „Da” | Decizia cere confirmare; după confirmare nu se mai pot trimite versiuni | |
| T24 | F19 | Exportul CSV al tuturor tabelelor după scenarii | Sunt salvate versiunile, rezultatele testelor, observațiile confirmate și eliminate, nivelurile de indicii cu momentul deblocării și marcajele | |
| T25 | N4 | Exportul `llm_calls.csv` | Fiecare apel LLM are tokenii și costul; costul per trimitere se poate calcula | |
| T26 | N3 | LLM indisponibil (backend repornit cu bugetul LLM 0) | Se afișează doar rezultatele testelor, cu un mesaj; aplicația nu se blochează | |
| T27 | §5 | Fluxul complet: alege problema → v1 → marcaje → v2 → comparare → soluția corectă → „Am terminat” | Toți pașii din §5 merg în ordine, fără erori | |

## Rezultat

| Secțiune | Scenarii | ✅ | ⚠️ | ❌ |
|---|---|---|---|---|
| A. Pornire și probleme | 4 | | | |
| B. Execuție și teste | 6 | | | |
| C. Versiuni | 3 | | | |
| D. Observații și indicii | 6 | | | |
| E. Variante | 3 | | | |
| F. Control, jurnal, robustețe | 5 | | | |
| **Total** | **27** | | | |

## Rularea din 5 decembrie 2026

Rulate în browser (Playwright), pe `main` (commit `87b9e28`), cu LLM-ul real (`claude-haiku-5-5`). Cost total: 0,0013 $.

| ID | Ce s-a observat |
|---|---|
| T01 | `docker compose up --build`: toate serviciile pornite în 77 s; piston-init a terminat cu succes; 20 de probleme, 7 categorii. Repo-ul nu era o clonă nouă, ci `main` actualizat. |
| T02 | 20 de probleme: câte 3 pe categorie, 2 la programare dinamică; fiecare filtru arată doar categoria aleasă; „Programare dinamică + Ușoară” → 1 problemă; „Grafuri + Ușoară” → „Nicio problemă pentru filtrele alese.” |
| T03 | Enunț, 2 exemple, constrângeri, limita de timp; editorul pornește cu `def two_sum(nums: list[int], target: int) -> list[int]:` |
| T04 | 26 de răspunsuri verificate (lista, toate cele 20 de probleme, istoricul celor 5 sesiuni): niciunul nu conține soluția de referință, lista testelor ascunse, generatorul, termenii interziși, lanțurile, varianta sau participantul. Pentru un test **picat** se văd inputul și rezultatul așteptat, cum cere F5. |
| T05 | Soluția corectă: 14/14, pe grupurile de bază, limită și mari; eficiență `ok`; LLM-ul nu a fost apelat. |
| T06 | v2: 3 teste picate, fiecare cu input, așteptat și obținut (de exemplu `nums = [3,3], target = 6`: așteptat `[0,1]`, obținut `[0,0]`). |
| T07 | v1: n = 100 și 1 000 corecte, 10 000 timeout, 100 000 nerulat; panta 2,07 (≈ n²); „prea lent”. |
| T08 | Cod cu buclă infinită pe inputuri mari: 12/14; doar `large-10000` (timeout) și `large-100000` (nerulat) pică; răspuns în 3,0 s. |
| T09 | Cod care accesează internetul: `URLError: Temporary failure in name resolution`; aplicația merge mai departe. |
| T10 | Timpii celor 8 trimiteri: 6,1 / 7,9 / 1,9 / 11,1 / 3,0 / 8,6 / 6,2 / 3,7 s. Maximum 11,1 s (sub 30 s). |
| T11 | Versiunile v1, v2, v3, numerotate în ordine. |
| T12 | v1 → v2: rezolvat `large-10000`, `large-100000`; regresie nouă `edge-same-value-twice`, `edge-half-target-once`, `edge-zeros`; rămas: nimic. |
| T13 | Diff vizual v1 → v3; lista: „v1: 12 din 14 teste, prea lentă”, „v2: 11 din 14”, „v3: 14 din 14”. |
| T14 | v1: o observație de eficiență, linia 3, dovada „La n = 10 000 depășește limita de 1000 ms.”. v2: o observație de caz limită, linia 4 (evidențiată în editor), dovada `[3,3]` → `[0,0]` în loc de `[0,1]`, riscul și indiciul de nivel 1. |
| T15 | Azi: 2 observații propuse, ambele confirmate. În tot jurnalul: 52 confirmate și afișate, 3 eliminate (`duplicate`, `invalid_input`, `not_slow`), neafișate, dar salvate cu motivul. Eșantionul de eliminări e mic. |
| T16 | Nivelul 1 implicit; „Mai mult ajutor” → 2 → 3; după 3 butonul dispare. |
| T17 | 0 termeni interziși în risc și indiciile 1-2. „Dicționar” apare în nivelul 1 la v2, dar e permis: studentul folosește deja un dicționar (`allowedIfCode`). Verificarea e automată, pe termeni; scurgerea „de sens” se verifică manual în evaluare (PRD 10.1). |
| T18 | Utilă → Falsă → Utilă: marcajul se schimbă de fiecare dată și e salvat (3 rânduri în `feedback`). |
| T19 | Codul din editor e identic înainte și după fiecare trimitere. |
| T20 | Baseline A: 11/14; fără observații, clasificare sau mesaj LLM; LLM-ul nu a fost apelat. |
| T21 | Baseline B: răspuns liber în Markdown, cu blocul de cod corectat; fără clasificare, observații sau niveluri. |
| T22 | După linkul `?mode=baseline_a&participant=P7`, adresa devine `/problems/two-sum`; varianta și participantul nu apar în pagină. |
| T23 | „Nu încă” anulează; „Da, am terminat” dezactivează trimiterea și afișează „Ai marcat problema ca terminată”. |
| T24 | Jurnalul conține cele 3 sesiuni (cu varianta și momentul terminării), 7 versiuni cu rezultatele testelor și durata, observațiile, 4 deblocări de indicii cu ora și 3 marcaje cu ora. |
| T25 | 3 apeluri LLM, fiecare cu tokenii și costul: 0,00034 $, 0,00057 $, 0,00040 $. |
| T26 | Cu bugetul LLM 0: 11/14 teste afișate, mesajul „Asistentul nu mai este disponibil. Rezultatele testelor sunt complete.”, trimiterea rămâne posibilă. Reîncercarea la JSON invalid nu se poate provoca din interfață; o acoperă testul automat `FeedbackFlowTest.invalidJsonIsRetriedOnceThenOnlyTestsAreShown` (trece). |
| T27 | Fluxul complet a mers fără erori: listă → two sum → v1 → v2 → marcaje și indicii → comparare → soluția corectă → „Am terminat”. |
