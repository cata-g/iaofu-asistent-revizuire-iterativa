package ro.upb.iaofu.reviewer.observation;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.upb.iaofu.reviewer.common.ConflictException;
import ro.upb.iaofu.reviewer.common.NotFoundException;
import ro.upb.iaofu.reviewer.session.SubmissionRepository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Shows observations to the student, unlocks hints and records feedback. */
@Service
public class ObservationService {

    public static final int LEVELS = 3;
    /** Same problem in the next version: same type, line at most this far from the previous one. */
    static final int SAME_PROBLEM_LINE_DISTANCE = 2;
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };

    private final ObservationRepository observations;
    private final HintRevealRepository reveals;
    private final FeedbackRepository feedback;
    private final SubmissionRepository submissions;
    private final JsonMapper json;

    public ObservationService(ObservationRepository observations, HintRevealRepository reveals,
                              FeedbackRepository feedback, SubmissionRepository submissions, JsonMapper json) {
        this.observations = observations;
        this.reveals = reveals;
        this.feedback = feedback;
        this.submissions = submissions;
        this.json = json;
    }

    public record HintResponse(int level, String text, int levelsAvailable) {
    }

    /**
     * Marks confirmed observations as shown and records level 1 as revealed for each. When the same
     * problem was open in the previous version, the levels the student had unlocked there stay
     * unlocked (logged as carried over, so they do not count as levels asked for again).
     */
    @Transactional
    public void show(List<Observation> shown) {
        List<Observation> previous = previousShown(shown);
        Map<UUID, Integer> previousLevels = unlockedLevels(previous.stream().map(Observation::getId).toList());
        for (Observation o : shown) {
            o.setShown(true);
            observations.save(o);
            reveals.save(new HintReveal(o.getId(), 1));
            int carried = previous.stream().filter(p -> sameProblem(p, o))
                    .mapToInt(p -> previousLevels.getOrDefault(p.getId(), 1)).max().orElse(1);
            for (int level = 2; level <= carried; level++) {
                reveals.save(new HintReveal(o.getId(), level, true));
            }
        }
    }

    private List<Observation> previousShown(List<Observation> shown) {
        if (shown.isEmpty()) {
            return List.of();
        }
        return submissions.findById(shown.getFirst().getSubmissionId())
                .flatMap(s -> submissions.findBySessionIdAndVersion(s.getSessionId(), s.getVersion() - 1))
                .map(p -> observations.findBySubmissionIdInAndShownTrueOrderByCreatedAtAsc(List.of(p.getId())))
                .orElse(List.of());
    }

    static boolean sameProblem(Observation previous, Observation current) {
        if (!previous.getType().equals(current.getType())) {
            return false;
        }
        if (previous.getLine() == null || current.getLine() == null) {
            return true;
        }
        return Math.abs(previous.getLine() - current.getLine()) <= SAME_PROBLEM_LINE_DISTANCE;
    }

    private Map<UUID, Integer> unlockedLevels(Collection<UUID> observationIds) {
        return reveals.findByObservationIdIn(observationIds).stream()
                .collect(Collectors.toMap(HintReveal::getObservationId, HintReveal::getLevel, Math::max));
    }

    @Transactional
    public HintResponse nextHint(UUID observationId) {
        Observation o = shownObservation(observationId);
        int current = reveals.findTopByObservationIdOrderByLevelDesc(observationId)
                .map(HintReveal::getLevel).orElse(0);
        if (current >= LEVELS) {
            throw new ConflictException("All hint levels are already unlocked");
        }
        int next = current + 1;
        reveals.save(new HintReveal(observationId, next));
        return new HintResponse(next, hints(o).get(next - 1), LEVELS);
    }

    @Transactional
    public void feedback(UUID observationId, String verdict) {
        if (!Feedback.USEFUL.equals(verdict) && !Feedback.FALSE.equals(verdict)) {
            throw new IllegalArgumentException("verdict must be 'useful' or 'false'");
        }
        shownObservation(observationId);
        feedback.save(new Feedback(observationId, verdict));
    }

    /** Views of the observations shown for the given submissions, keyed by submission id. */
    @Transactional(readOnly = true)
    public Map<UUID, List<ObservationView>> viewsBySubmission(Collection<UUID> submissionIds) {
        List<Observation> shown = observations.findBySubmissionIdInAndShownTrueOrderByCreatedAtAsc(submissionIds);
        List<UUID> ids = shown.stream().map(Observation::getId).toList();
        List<HintReveal> revealed = reveals.findByObservationIdIn(ids);
        Map<UUID, Integer> levels = revealed.stream()
                .collect(Collectors.toMap(HintReveal::getObservationId, HintReveal::getLevel, Math::max));
        Set<UUID> continued = revealed.stream().filter(HintReveal::isCarriedOver).map(HintReveal::getObservationId)
                .collect(Collectors.toSet());
        Map<UUID, String> verdicts = feedback.findByObservationIdInOrderByCreatedAtAsc(ids).stream()
                .collect(Collectors.toMap(Feedback::getObservationId, Feedback::getVerdict, (a, b) -> b));
        return shown.stream().sorted(Observation.DISPLAY_ORDER).collect(Collectors.groupingBy(Observation::getSubmissionId,
                Collectors.mapping(o -> view(o, levels.getOrDefault(o.getId(), 1), verdicts.get(o.getId()),
                        continued.contains(o.getId())), Collectors.toList())));
    }

    public List<ObservationView> views(UUID submissionId) {
        return viewsBySubmission(List.of(submissionId)).getOrDefault(submissionId, List.of());
    }

    ObservationView view(Observation o, int unlockedLevels, String verdict, boolean continued) {
        List<String> hints = hints(o);
        List<ObservationView.Hint> visible = IntStream.rangeClosed(1, Math.min(unlockedLevels, LEVELS))
                .mapToObj(level -> new ObservationView.Hint(level, hints.get(level - 1)))
                .toList();
        return new ObservationView(o.getId(), o.getType(), o.getLine(), evidence(o), o.getRisk(), visible, LEVELS,
                verdict, continued);
    }

    private ObservationView.Evidence evidence(Observation o) {
        if ("efficiency".equals(o.getType())) {
            String description = o.getStudentOutputJson() == null ? null : json.readTree(o.getStudentOutputJson()).asString();
            return new ObservationView.Evidence(null, null, null, description);
        }
        return new ObservationView.Evidence(readOrNull(o.getEvidenceInputJson()), readOrNull(o.getStudentOutputJson()),
                readOrNull(o.getExpectedOutputJson()), null);
    }

    private JsonNode readOrNull(String text) {
        return text == null ? null : json.readTree(text);
    }

    private List<String> hints(Observation o) {
        return json.readValue(o.getHintsJson(), STRING_LIST);
    }

    private Observation shownObservation(UUID id) {
        return observations.findById(id).filter(Observation::isShown)
                .orElseThrow(() -> new NotFoundException("Observation " + id + " not found"));
    }
}
