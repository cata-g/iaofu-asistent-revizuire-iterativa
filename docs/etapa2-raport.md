# Etapa 2: prototip și rezultate preliminare

**Asistent de revizuire iterativă pentru exerciții de algoritmică.** Tema 18, *Revizuirea codului cu indicii pentru autor*. Inteligență artificială orientată către factorul uman, Master Știința Datelor, Politehnica București, 2026-2027.

## 1. Ce am construit

Un student rezolvă o problemă de algoritmică în mai multe versiuni. La fiecare versiune, aplicația rulează codul pe teste ascunse, arată ce s-a rezolvat, ce regresie a apărut și ce a rămas, și oferă observații cu indicii gradate care nu dau soluția. **LLM-ul propune ipoteze, iar faptele vin din execuție:** o observație ajunge la student doar dacă un contraexemplu rulat o confirmă.

Prototipul acoperă tot fluxul de lucru planificat (alegerea problemei, versiuni succesive, observații, marcaje, terminare) și pornește cu o singură comandă (`docker compose up --build`). Aceeași interfață servește trei variante, alese din linkul de studiu și ascunse participantului:

| Variantă | Ce primește studentul |
|---|---|
| **Sistemul propus** | rezultatele testelor, clasificarea față de versiunea anterioară, 1-3 observații verificate, fiecare cu dovadă, risc și 3 niveluri de indiciu |
| **Baseline A** | doar rezultatele testelor, ca pe LeetCode |
| **Baseline B** | rezultatele testelor și același LLM întrebat „ce e greșit aici?”, fără verificare și fără niveluri |

**Date.** 20 de probleme, câte 2-3 pe fiecare din cele 7 categorii planificate (hashing, doi pointeri, sortare și intervale, stivă, căutare binară, grafuri, programare dinamică). Fiecare are:

- enunț, exemple și semnătură;
- soluție de referință;
- teste de bază și cazuri limită;
- un generator de inputuri mari (n = 10² … 10⁵);
- termeni interziși pentru indicii;
- un lanț de 3 versiuni intenționat greșite, cu observațiile de referință notate dinainte. În total sunt 60 de versiuni adnotate.

Setul e împărțit în 5 probleme de reglare și 15 de test. Pe setul de test nu am rulat încă nicio evaluare.

## 2. Implementare

| Componentă | Cum e făcută |
|---|---|
| **Execuția** | Piston găzduit local, în Docker (izolat, fără rețea). Un harness Python rulează fiecare test cu limita lui de timp, deci o buclă infinită afectează doar testul ei. Timpii se măsoară pe n = 10²…10⁵, iar panta log-log estimează complexitatea. Corectitudinea pe inputurile mari se verifică prin hash față de referință. |
| **Clasificarea versiunilor** | Deterministă, din testele picate: rezolvat, regresie nouă, rămas, plus schimbarea de eficiență. |
| **Generatorul de observații** | `claude-haiku-5-5`, cu ieșire structurată (JSON). Primește enunțul, diff-ul, testele picate, timpii, clasificarea și observațiile afișate la versiunea anterioară. |
| **Verificatorul prin contraexemplu** | Rulează codul studentului și referința pe inputul-dovadă propus. Observația e confirmată doar dacă rezultatele diferă. O observație de eficiență e confirmată doar de un timeout sau de o eroare măsurată pe inputurile mari. Inputurile imposibile sunt respinse (`is_valid`). |
| **Filtrul anti-scurgere** | Caută termenii interziși ai problemei în risc și în indiciile de nivel 1-2, inclusiv formele flexionate și fără diacritice. Cere modelului rescrierea, de cel mult 2 ori, iar dacă textul încă dezvăluie soluția, observația e eliminată. |
| **Indicii gradate** | Implicit e vizibil doar nivelul 1; studentul cere fiecare nivel următor. Dacă aceeași problemă rămâne în versiunea următoare, nivelurile deschise se păstrează. |
| **Jurnalul** (PostgreSQL) | Fiecare versiune, rezultatele testelor, observațiile confirmate și eliminate (cu motivul), indiciile deblocate (cu momentul), marcajele studentului și fiecare apel LLM (prompt, răspuns brut, tokeni, cost, latență). Toate se exportă CSV. |
| **Evaluarea** | Un runner trece lanțurile prin toate variantele. Calculează metricile de evaluare planificate (precizie, erori ratate, clasificare, efectul verificatorului, cost), o ablație a verificatorului, intervale Wilson de 95% și analiza automată a erorilor, cu coloane pentru confirmarea manuală. |

**Stack:** Spring Boot 4 (Java 21), React + Vite + TypeScript, cu editorul și diff-ul Monaco, MUI, PostgreSQL și Piston. Calitatea e verificată de 97 de teste backend (Piston și LLM-ul sunt simulate) și de CI pe fiecare PR. Am mai scris 27 de scenarii de acceptare, derivate din cerințele funcționale; toate au trecut în browser (`docs/test-scenarios.md`).

## 3. Probleme întâmpinate

1. **Execuția izolată.** API-ul public Piston nu mai e liber, așa că îl găzduim local. Containerul cere `--privileged` și cgroup v2, care pe Windows înseamnă WSL actualizat. Clientul HTTP Java trimitea antete de upgrade la HTTP/2 pe care Piston le refuza, deci am forțat HTTP/1.1.
2. **Limita de CPU a sandbox-ului.** Piston oprea tot procesul după 3 s de CPU. Un student cu bucle infinite pe mai multe teste primea „eroare” în loc de rezultate pe fiecare test. Am egalat limita de CPU cu cea de timp și am redus limita pe testele mici la 1 s, ca o trimitere să rămână sub 30 s (N1).
3. **Confuzia între tipuri.** Principala sursă de erori a fost eticheta `correctness` față de `edge_case`: diagnosticul era bun, dar tipul diferit de cel din cheia de răspuns. Am legat tipul de grupul testelor picate și am cerut linia cauzei, nu a simptomului. Pe setul de reglare, precizia strictă a urcat de la 0,73-0,81 la 0,87 (secțiunea 4).
4. **Verificatorul accepta doar timeout-uri.** Un DFS recursiv care cade cu `RecursionError` pe grila mare era diagnosticat corect de LLM, dar observația era eliminată. Am extins verificarea la erorile măsurate pe inputurile mari.
5. **Scurgerile în română.** Filtrul ratara formele flexionate („dicționarul”) și riscul, care se afișează împreună cu nivelul 1. Acum potrivește prefixe pentru termenii lungi și verifică și riscul. Un termen devine permis dacă studentul folosește deja construcția respectivă.
6. **Răspunsuri LLM invalide și indisponibilitate.** Ieșirea structurată, cu o reîncercare la JSON invalid, a eliminat aproape toate erorile de format. O observație cu forma greșită se elimină singură, fără să le piardă pe celelalte. La expirarea cheii API sau la atingerea plafonului de cost, aplicația afișează doar rezultatele testelor (N3).
7. **Buguri găsite în testarea din browser** (17, toate reparate):

    - dublu-click pe „Trimite” crea două versiuni simultane;
    - un refresh pierdea sesiunea;
    - după redimensionarea ferestrei, panoul cu butoane ieșea din ecran;
    - pe ecranele mici, coloanele se suprapuneau;
    - după un redeploy, browserul rula versiunea veche a aplicației.

## 4. Rezultate preliminare

**Toate cifrele de mai jos sunt pe setul de reglare** (5 probleme, 15 versiuni), pe care am ajustat promptul. Sunt deci favorabile sistemului și nu țin locul evaluării finale. Potrivirea **strictă** cere același tip și aceeași linie (±1) ca referința. Cea **lenientă** consideră `correctness` și `edge_case` un singur tip.

| Rulare (sistemul propus) | Precizie strictă | Recall strict | Precizie lenient | Recall lenient |
|---|---|---|---|---|
| Prompt inițial, 7 nov. | 0,81 | 0,80 | 1,0 | 1,0 |
| Prompt inițial, 5 dec. | 0,73 | 0,73 | 1,0 | 0,93 |
| Prompt actual, 3 rulări | 0,87-0,88 | 0,87 | 1,0 | 1,0 |

Cu promptul actual, singurele erori rămase sunt aceleași două versiuni, la care regula de tip și cheia de răspuns nu se potrivesc. Între rulări, variația a scăzut de la 0,73-0,81 la 0,87-0,88.

| | Sistemul propus | Baseline B | Baseline A |
|---|---|---|---|
| Clasificarea versiunilor | corectă 15/15 | – | – |
| Răspunsuri care dau codul soluției | nu, prin design: indicii pe niveluri, fără cod | **15/15** | – |
| Apeluri LLM pe trimitere | 1,3 | 1 | 0 |
| Cost pe trimitere | 0,0006 $ | 0,0004 $ | 0 |
| Timp mediu / maxim pe trimitere | 8,2 s / 12,9 s | 7,2 s / 8,6 s | 2,7 s / 3,3 s |

- **Efectul verificatorului** e încă greu de măsurat pe acest set. Într-o rulare a eliminat o afirmație falsă (un bug inexistent la valid-parentheses, `same_output`); în cele trei rulări cu promptul actual, 0 din 16. Explicația probabilă: 10 din 12 dovezi erau teste picate, copiate de model din rezultate, deci confirmarea era aproape automată. Evaluarea finală raportează separat sursa dovezii și ablația „fără verificator”.
- **Scurgeri.** Verificarea automată pe 48 de observații afișate, din toate cele 7 categorii, a găsit 0 termeni interziși în risc și în indiciile de nivel 1-2. Scurgerea de sens, adică o soluție formulată fără termenii interziși, se verifică manual în Etapa 3.
- **Limite:**

    - Setul de reglare e mic: la 15 versiuni, intervalul de încredere de 95% pentru o proporție de 0,87 este aproximativ 0,62-0,96.
    - Problemele și adnotările au fost scrise de un model Claude, iar sistemul evaluat folosește tot un model Claude. Evaluarea poate fi deci favorabilă sistemului.
    - Temperatura nu se poate fixa la modelele actuale. Reproductibilitatea vine din răspunsurile salvate, nu din rerulare.

## 5. Preambul pentru Etapa 3

1. **Evaluarea automată finală** se face pe setul de test (15 probleme, 45 de versiuni), rulat o singură dată, pentru sistemul propus și Baseline B. Raportăm:

    - precizia și recall-ul, strict și lenient, cu intervale;
    - erorile ratate, ponderate după severitate;
    - acuratețea clasificării;
    - ablația verificatorului;
    - costul.

    Răspunsurile Baseline B și un eșantion de indicii se etichetează manual, de doi membri, independent. Erorile se încadrează pe cauze, pornind de la `errors.csv`.

2. **Studiul cu utilizatori** se face cu 4-6 colegi. Fiecare rezolvă trei probleme similare, câte una pe fiecare variantă, în ordine rotită, cu 15 minute pe problemă. Linkurile se generează cu `scripts/study_links.py`. Măsurăm:

    - rezolvarea: câți termină și după câte versiuni;
    - autonomia: nivelurile cerute (fără cele păstrate automat) și o scală 1-5;
    - încrederea: observațiile marcate utile sau false.

    Rezultatele sunt exploratorii: medie și interval pe variantă, plus observații calitative.

3. **O singură îmbunătățire, justificată de date** (săptămâna 12), aleasă după analiza erorilor și după studiu, cu evaluarea rulată înainte și după. Candidatul principal: dovezi construite de model, nu doar teste copiate, ca verificatorul să aibă ce elimina.

4. **Livrabilele finale:** codul cu setul de test, raportul de 4-6 pagini și demo-ul de 7 minute.

**Întrebare deschisă:** vrem confirmarea profesorului pentru interpretarea „modificării de cod” ca diferența dintre versiunile succesive ale aceluiași student.
