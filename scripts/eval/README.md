# Evaluarea automată

`run_eval.py` rulează lanțurile de versiuni dintr-un set (`problems/split.json`) prin aplicația pornită, o dată pentru fiecare variantă. Apoi compară rezultatele cu observațiile de referință din `chain.json` (PRD 10.1).

```
docker compose up -d
python scripts/eval/run_eval.py --set tuning                       # toate variantele
python scripts/eval/run_eval.py --set tuning --modes proposed       # doar sistemul propus
python scripts/eval/run_eval.py --reanalyse results/eval/<run>      # recalculează, fără apeluri LLM
```

Costul unei rulări complete pe setul de reglare (5 probleme × 3 versiuni × 3 variante) a fost de **0,015 $**. Fiecare trimitere în `proposed` sau `baseline_b` costă aproximativ 0,0005 $.

## Ce produce

Rezultatele ajung în `results/eval/<run-id>-<set>/`, director ignorat de git. O rulare pe care vreți s-o păstrați o adăugați explicit în git.

| Fișier | Conținut |
|---|---|
| `responses.jsonl` | fiecare răspuns al API-ului; din el se poate reface analiza fără apeluri LLM noi |
| `summary.json`, `summary.md` | metricile pe variantă |
| `observations.csv` | toate observațiile propuse de LLM, confirmate sau eliminate, cu motivul, potrivirea cu referința și sursa inputului-dovadă (`evidence_source`) |
| `reference_matches.csv` | fiecare observație de referință și dacă a fost găsită |
| `errors.csv` | analiza erorilor pentru `proposed`: fiecare observație afișată care nu se potrivește cu nicio referință și fiecare referință ratată, cu cauza probabilă și coloane `(manual)` pentru confirmare |
| `baseline_b_review.csv` | răspunsurile Baseline B lângă referință, pentru etichetare manuală |
| `hints_review.csv` | indiciile de nivel 1 afișate, pentru verificarea manuală a scurgerilor |

## Metricile

| Metrică | Definiție |
|---|---|
| `precision` | observații afișate care se potrivesc cu o referință ÷ observații afișate |
| `recall` | referințe găsite ÷ referințe |
| `missedSeverityWeighted` | ponderea erorilor ratate, cu greutatea `high` = 3, `medium` = 2, `low` = 1 |
| `*Lenient` | la fel, dar `correctness` și `edge_case` se consideră același tip (ambele înseamnă răspuns greșit, iar granița e subiectivă) |
| `classificationAccuracy` | versiuni la care clasificarea (rezolvat, regresie, rămas) e identică cu cea dedusă din `expectedFailures` |
| `rejectedByReason` | efectul verificatorului: câte propuneri a eliminat și de ce |
| `leakRewrites` | observații ale căror indicii au trebuit rescrise de filtrul anti-scurgere |
| `costUsd`, `tokens`, `llmCalls` | din `llm_call` |
| `answersWithCode` | răspunsuri Baseline B care conțin un bloc de cod, adică probabil soluția |
| `withoutVerifier.*` | ablația verificatorului: precizia și recall-ul dacă studentul ar vedea **toate** observațiile propuse, fără verificare. Diferența față de `precision` / `recall` e efectul verificatorului |
| `verifierRejected` | observații eliminate prin rulare (`invalid_input`, `same_output`, `reference_error`, `not_slow`); `duplicate` și `leak` nu intră aici |
| `verifierRejectedMatchingReference` | dintre ele, câte se potriveau cu o referință: diagnostic bun, dar inputul-dovadă nu a arătat eroarea. Sunt erori reale pierdute de verificator |
| `evidenceSource` | pentru `correctness` și `edge_case`, de unde vine inputul-dovadă: `failed_test` (un test picat, copiat din rezultate), `new_input` (un input scris de model) sau `unparseable`; cu rata de confirmare pe fiecare. Arată cât lucrează verificatorul efectiv: dacă aproape toate dovezile sunt teste picate, confirmarea e aproape automată |
| `intervals` | pentru fiecare proporție: numărul (`38/46`), valoarea și intervalul de încredere de 95% Wilson. `missedSeverityWeighted` nu are interval, pentru că e o medie ponderată, nu o proporție |

## Analiza erorilor (`errors.csv`, `errorCauses`)

Ce e eroare decide potrivirea strictă; cauza spune de ce. Cauzele sunt atribuite automat, după reguli simple, deci trebuie confirmate de mână în coloana `cause (manual)`.

| Tip | Cauză | Înseamnă |
|---|---|---|
| `false_positive` | `type_confusion` | locul e bun, dar tipul e celălalt din familia „răspuns greșit” (`correctness` față de `edge_case`) |
| | `wrong_line` | tipul de problemă există în referință, dar pe altă linie |
| | `wrong_type` | linia e a unei referințe, dar din cealaltă familie (răspuns greșit față de eficiență) |
| | `no_line` | observație de răspuns greșit fără linie validă |
| | `not_in_reference` | nimic asemănător în referință: fie o eroare reală lipsă din cheia de răspuns, fie una inventată (de verificat de mână) |
| `missed` | `type_confusion` | găsită, dar cu celălalt tip din familie |
| | `rejected_<motiv>` | propusă, dar eliminată (de exemplu `rejected_same_output`: inputul-dovadă nu a arătat eroarea) |
| | `wrong_line` / `no_line` | modelul a propus o problemă din aceeași familie, dar în alt loc sau fără linie |
| | `not_proposed` | modelul nu a propus nimic din familia ei |
| | `llm_<stare>` | LLM-ul nu a dat observații (de exemplu `llm_failed`, `llm_not_used` când codul nu rulează) |

Același caz poate apărea de două ori, o dată ca `false_positive` și o dată ca `missed` (de exemplu la `type_confusion`): sunt cele două fețe ale aceleiași greșeli, una pentru precizie, cealaltă pentru recall.

**Potrivirea:** o observație se potrivește cu o referință dacă are același tip și o linie aflată la cel mult o linie distanță de liniile din referință.

**Baseline B** răspunde în text liber, deci precizia lui nu se poate calcula automat. Se completează coloanele `(manual)` din `baseline_b_review.csv`: afirmații adevărate, afirmații false și dacă dă soluția.

## Limite

- Intervalele presupun observații independente. Observațiile din aceeași versiune sau problemă nu sunt complet independente, deci intervalele reale sunt ceva mai largi; în raport, prezentați-le ca orientative.
- Modelele Claude actuale nu acceptă temperatură fixată. Reproductibilitatea vine din `responses.jsonl` și din exporturi, nu din rerulare.
- Rezultatele pe setul de reglare **nu** sunt cifrele pentru raport: lanțurile și referințele lui au fost scrise împreună cu promptul. Cifrele pentru raport vin din setul de test, rulat o singură dată, la final.
