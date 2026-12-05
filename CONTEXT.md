# CONTEXT: Asistent de revizuire iterativă pentru exerciții de algoritmică

Acest fișier mută în repo tot contextul din conversația de planificare, ca dezvoltarea să poată continua în Claude Code. Specificația completă e în [`docs/PRD.md`](docs/PRD.md); aici sunt deciziile, motivele lor, starea proiectului și ce urmează.

## 1. Cursul și tema

- Curs: **Inteligență artificială orientată către factorul uman**, Master Știința Datelor, anul I, semestrul I, 2026-2027, Politehnica București.
- Tema: **18 – Revizuirea codului cu indicii pentru autor**. Textul temei: asistentul găsește probleme concrete într-o modificare de cod, explică riscul și oferă un indiciu, fără să rescrie automat proiectul; autorul marchează sugestiile utile și pe cele false. Date: 20-30 de modificări mici cu observații de referință și teste. Evaluare: precizia observațiilor, severitatea erorilor ratate, rata de acceptare, capacitatea autorului de a rezolva singur.
- Echipă de 3. Proprietarul repo-ului: Cătălin (`cata-g`).
- Cerințe comune pentru orice temă: utilizator, sarcină și decizie rămasă la om; o componentă IA evaluabilă și o variantă de referință simplă (un apel la LLM fără evaluare nu ajunge); set de test separat de cel de reglare; test cu utilizatori dacă e fezabil (concluzii exploratorii); proveniența datelor, limite, cost estimat și cum se corectează un rezultat.
- Grila notei finale: 30% componenta IA și comparația cu referința, 25% adecvarea pentru utilizator și controlul oferit, 25% evaluarea și analiza erorilor, 10% reproductibilitate, 10% demonstrație și claritatea raportului.

## 2. Ideea, într-o frază

Un student rezolvă o problemă de algoritmică în mai multe versiuni; la fiecare versiune, asistentul arată ce s-a rezolvat, ce regresie a apărut și ce a rămas, prin indicii gradate care nu dau soluția. **LLM-ul e un generator de ipoteze: faptele vin din execuția codului, iar o observație ajunge la student doar dacă un contraexemplu rulat o confirmă.**

## 3. Decizii luate și de ce

| Decizie | De ce |
|---|---|
| „Modificarea de cod” = diferența dintre versiuni succesive ale aceluiași student (v1 → v2) | Se potrivește direct cu formularea temei; de confirmat cu profesorul |
| Probleme de tip LeetCode, nu proiecte reale | Avem teste și o soluție de referință, deci adevăr de bază măsurabil |
| Set **predefinit** de probleme, scrise de echipă | Verificatorul are nevoie de soluția de referință și de teste ascunse; fără probleme de drepturi |
| Verificare prin **contraexemplu** | Atacă riscul principal (observații false) și face diferența față de un simplu wrapper peste LLM |
| Clasificarea rezolvat / regresie / rămas e **deterministă** (din teste), nu din LLM | LLM-ul doar o formulează |
| Indicii pe **3 niveluri**, după cât din soluție dezvăluie (nu după gravitate) | Păstrează autonomia studentului; metrică: niveluri cerute până la rezolvare |
| Filtru anti-scurgere cu termeni interziși per problemă | Indiciile de nivel 1-2 nu au voie să numească tehnica |
| Baseline A = doar teste (ca LeetCode); Baseline B = același LLM cu „ce e greșit aici?” | Implementate în aceeași aplicație, cu același model, ca diferențele să vină doar din tipul de feedback; produsele reale nu permit control și jurnalizare |
| Studiu within-subjects: fiecare participant testează toate cele 3 variante, pe 3 probleme similare, în ordine rotită (6 ordini) | Cu 4-6 participanți, diferențele dintre oameni ar acoperi diferențele dintre variante |
| Stack: React + Vite + TS + `@monaco-editor/react`; Spring Boot; Piston în Docker; PostgreSQL | Alegerea echipei; Monaco are DiffEditor și decorații pe linii |
| Piston **găzduit local** | API-ul public Piston nu mai e liber din 15 februarie 2026; containerul cere `--privileged` și cgroup v2 |
| Doar Python, fără autentificare, probleme în fișiere | Limitează prima versiune la un flux complet |
| Termenul „versiuni”, nu „tranziții” | Decizie de vocabular: `VersionClassifier`, „clasificatorul de versiuni” |
| Muncă pe **felii verticale**, nu pe straturi | Fiecare membru face puțin din toate și poate lucra asincron |

## 4. Starea proiectului (27 noiembrie 2026)

Prototipul merge cap-coadă: `docker compose up --build` pornește toată aplicația cu cele trei variante.

| Issue | Stare |
|---|---|
| #29 Fundația și contractele | gata (PR #38). **Contractele din `docs/contracte.md` trebuie revizuite de toți trei.** |
| #30 Execuție și Baseline A | gata (PR #39) |
| #32 Versiuni și indicii gradate | gata (PR #40) |
| #31 Observații verificate și Baseline B | gata (PR #41) |
| #33 Setul de probleme | 20 de probleme, toate cu lanțuri de 3 versiuni: 5 de **reglare** (PR #42) și 15 de **test**, câte 2-3 pe fiecare din cele 7 categorii. Toate trec `check_problem.py`. |
| #34 Integrare | gata (PR #43) |
| #35 Evaluarea | runner-ul și metricile sunt gata; notebook-ul și analiza erorilor rămân de făcut |
| #36, #37 | de făcut |

Decizii luate în implementare (de revizuit):

- **LLM:** SDK-ul oficial Anthropic pentru Java, modelul `claude-haiku-5-5`, thinking adaptiv la effort `low`, ieșire structurată. ~0,0005 $ per trimitere. Plafonul de cost e impus în cod (`LLM_BUDGET_USD`).
- **UI:** MUI. Monaco e inclus în bundle, ca studiul să meargă și fără internet.
- **Filtrul anti-scurgere** verifică și riscul (afișat odată cu nivelul 1). Termenii lungi prind și formele flexionate. `allowedIfCode` permite un termen dacă studentul folosește deja construcția.
- **Verificatorul** respinge inputurile care nu respectă constrângerile (`inputs.is_valid`), ca să nu „confirme” observații pe inputuri imposibile.
- LLM-ul **nu e apelat** când toate testele trec, în nicio variantă.
- Clasificarea se salvează pentru toate variantele (pentru analiză), dar se afișează doar în `proposed`.

Proveniența problemelor: toate cele 20 de probleme, lanțurile și observațiile de referință au fost scrise de Claude, la cererea echipei (decizia din 27 noiembrie 2026). Sunt probleme clasice, de tip LeetCode, dar cu enunțurile scrise de noi și cu testele generate de noi; niciun text nu e copiat. **Limită de menționat în raport:** sistemul evaluat folosește tot un model Claude, deci evaluarea pe setul de test poate fi favorabilă sistemului (date și model din aceeași familie). Atenuare: setul de test nu a fost folosit la reglarea promptului.

Pentru demo: [`docs/demo-checklist.md`](docs/demo-checklist.md) e lista de verificare a aplicației, cu bugurile găsite în testarea din browser.

Rezultatul pe setul de reglare (15 versiuni), prima rulare (7 noiembrie): precizie 0,81, recall 0,80, acuratețea clasificării 1,0. A doua rulare (5 decembrie), cu aceleași lanțuri: precizie 0,73, recall 0,73, clasificare 1,0; verificatorul a eliminat o observație falsă (`same_output`), iar filtrul a rescris indiciile a 3 observații. Diferența dintre rulări arată variația LLM-ului de la o rulare la alta. Cu `correctness` și `edge_case` considerate același tip: precizie 1,0 și recall 1,0 la prima rulare, 1,0 și 0,93 la a doua. Baseline B a dat cod în 15 din 15 răspunsuri. **Nu sunt cifre pentru raport**: setul de reglare a fost scris odată cu promptul.

## 5. Primul task: #29 (încheiat)

Rezultatul: după #29, fiecare felie (#30, #31, #32) poate porni doar cu `fixtures/`.

1. Schelet: `backend/` (Spring Boot, Java 21, Maven), `frontend/` (Vite + React + TS + `@monaco-editor/react`), `problems/`, `fixtures/`, `docs/`.
2. `docker-compose.yml` cu `piston` (privileged, Python instalat prin CLI-ul Piston), `postgres`, `backend`, `frontend` (nginx). Verificare: un `POST /api/v2/execute` cu `print(1)` merge.
3. `docs/contracte.md` cu:
   - schema problemei (enunț, exemple, semnătură, constrângeri, limită de timp, soluție de referință, teste de bază / limită / mari, categorie, dificultate, termeni interziși);
   - schema rezultatelor de test (pe test: trecut/picat, input, așteptat, obținut, eroare; timpi pe n = 10², 10³, 10⁴, 10⁵);
   - schema observației (id, tip `correctness | edge_case | efficiency`, linie, input-dovadă, risc, `hints[3]`, stare `confirmed | rejected`);
   - API-ul din PRD 8.3, cu request/response;
   - modelul de date: Session, Submission, Observation, HintReveal, Feedback.
4. `problems/two-sum.json`, complet, ca exemplu de referință.
5. `fixtures/`: rezultate de test pentru two sum v1 și v2, un răspuns LLM valid, unul invalid, perechea de versiuni v1/v2.
6. README cu `docker compose up`.

Exemplul two sum folosit peste tot în documentație:

- v1: două bucle, corectă, O(n²).
- v2: dicționar, dar adaugă elementul înainte să caute complementul → pică pe `[3, 2, 4]`, target 6, returnează `[0, 0]`.
- Clasificarea v1 → v2: rezolvat (complexitatea), regresie nouă (elementul folosit de două ori).
- Indicii pentru regresie: N1 „Pe [3, 2, 4] primești [0, 0]. Ce index apare de două ori?”; N2 „Contează ordinea în care adaugi și cauți în dicționar?”; N3 „Verifică complementul înainte să adaugi elementul curent.”

## 6. Convenții

- Un issue = un branch = un PR; fără push direct pe `main`. PR-ul închide issue-ul cu `Closes #n`.
- Contractele din `docs/contracte.md` se schimbă doar prin PR aprobat de toți trei.
- Documentația în română; codul, identificatorii și mesajele de commit în engleză.
- Cheia API pentru LLM doar din variabile de mediu (`.env`, ignorat de git); niciodată în cod.
- Soluțiile de referință și testele nu ajung niciodată în răspunsurile către frontend.
- Fără concluzii statistice din studiu: rezultate exploratorii (medie și interval pe variantă).

## 7. Calendar

| Săpt. | Reper |
|---|---|
| 4 | Fezabilitate: 5 probleme complete, Piston rulează, primul apel LLM |
| 5-6 | Etapa 1: plan de 2-4 pagini, prezentare de 5 minute |
| 7 | Control: Baseline A funcțional, setul de test fixat |
| 8-9 | Etapa 2: prototip, rezultate preliminare, demo de 6 minute |
| 10-11 | Test cu utilizatori |
| 12 | O îmbunătățire justificată de date, înghețarea funcțiilor |
| 13-14 | Final: cod, set de test, raport de 4-6 pagini, demo de 7 minute |

## 8. Întrebări deschise

- Confirmarea interpretării „modificării de cod” cu profesorul.
- Username-urile GitHub ale celor doi colegi și cine e A, B, C.
- ~~SDK-ul LLM~~: SDK-ul oficial Anthropic pentru Java.
- ~~Biblioteca de componente~~: MUI.
