-- Interogări pentru a arăta jurnalul în demo.
-- Rulare: docker compose exec postgres psql -U reviewer -d reviewer
-- apoi lipește o interogare. Fiecare se uită la ultima sesiune a unei variante,
-- deci nu trebuie copiat niciun id.

-- 1. Ultimele sesiuni, cu varianta (ascunsă studentului) și câte versiuni au.
SELECT s.mode, s.problem_id, s.participant_id, count(sub.id) AS versiuni,
       to_char(s.created_at, 'HH24:MI:SS') AS pornita, s.finished_at IS NOT NULL AS terminata
FROM session s LEFT JOIN submission sub ON sub.session_id = s.id
GROUP BY s.id ORDER BY s.created_at DESC LIMIT 6;

-- 2. Versiunile ultimei sesiuni din sistemul propus: teste, eficiență, LLM, durată.
SELECT version, passed || '/' || total AS teste, efficiency, llm_status, duration_ms AS ms
FROM submission
WHERE session_id = (SELECT id FROM session WHERE mode = 'proposed' ORDER BY created_at DESC LIMIT 1)
ORDER BY version;

-- 3. Observațiile propuse de LLM în ultima sesiune propusă: confirmate și eliminate, cu motivul.
SELECT sub.version, o.type, o.line, o.status, coalesce(o.reject_reason, '-') AS motiv, o.shown AS afisata,
       left(o.risk, 70) AS risc
FROM observation o JOIN submission sub ON sub.id = o.submission_id
WHERE sub.session_id = (SELECT id FROM session WHERE mode = 'proposed' ORDER BY created_at DESC LIMIT 1)
ORDER BY sub.version, o.created_at;

-- 4. Ce a cerut studentul: nivelurile de indiciu deblocate (cu ora) și marcajele.
SELECT sub.version, o.type, h.level AS nivel, h.carried_over AS pastrat_din_versiunea_anterioara,
       to_char(h.revealed_at, 'HH24:MI:SS') AS ora
FROM hint_reveal h JOIN observation o ON o.id = h.observation_id JOIN submission sub ON sub.id = o.submission_id
WHERE sub.session_id = (SELECT id FROM session WHERE mode = 'proposed' ORDER BY created_at DESC LIMIT 1)
ORDER BY h.revealed_at;

SELECT sub.version, o.type, f.verdict AS marcaj, to_char(f.created_at, 'HH24:MI:SS') AS ora
FROM feedback f JOIN observation o ON o.id = f.observation_id JOIN submission sub ON sub.id = o.submission_id
WHERE sub.session_id = (SELECT id FROM session WHERE mode = 'proposed' ORDER BY created_at DESC LIMIT 1)
ORDER BY f.created_at;

-- 5. Comparația celor trei variante: apeluri LLM, cost și timp pe trimitere.
SELECT s.mode, count(DISTINCT sub.id) AS trimiteri, count(c.id) AS apeluri_llm,
       round(coalesce(sum(c.cost_usd), 0) / nullif(count(DISTINCT sub.id), 0), 5) AS cost_per_trimitere_usd,
       round(avg(sub.duration_ms)) AS ms_mediu
FROM session s JOIN submission sub ON sub.session_id = s.id LEFT JOIN llm_call c ON c.submission_id = sub.id
GROUP BY s.mode ORDER BY s.mode;

-- 6. Apelurile LLM ale ultimei sesiuni propuse, pe scop (observații, reîncercare, rescriere anti-scurgere).
SELECT sub.version, c.purpose, c.input_tokens, c.output_tokens, c.cost_usd, c.latency_ms, c.success
FROM llm_call c JOIN submission sub ON sub.id = c.submission_id
WHERE sub.session_id = (SELECT id FROM session WHERE mode = 'proposed' ORDER BY created_at DESC LIMIT 1)
ORDER BY c.created_at;

-- 7. Răspunsul brut al modelului la ultimul apel (ce a propus LLM-ul, înainte de verificare).
SELECT purpose, left(response_text, 600) AS raspuns_brut
FROM llm_call WHERE response_text IS NOT NULL ORDER BY created_at DESC LIMIT 1;

-- 8. Ce a primit studentul în Baseline B (răspunsul liber al LLM-ului).
SELECT sub.version, left(sub.assistant_message, 500) AS raspuns_baseline_b
FROM submission sub
WHERE sub.session_id = (SELECT id FROM session WHERE mode = 'baseline_b' ORDER BY created_at DESC LIMIT 1)
ORDER BY sub.version;
