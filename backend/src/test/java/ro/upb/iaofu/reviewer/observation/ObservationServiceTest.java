package ro.upb.iaofu.reviewer.observation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ro.upb.iaofu.reviewer.common.ConflictException;
import ro.upb.iaofu.reviewer.common.NotFoundException;
import ro.upb.iaofu.reviewer.session.Mode;
import ro.upb.iaofu.reviewer.session.Session;
import ro.upb.iaofu.reviewer.session.SessionRepository;
import ro.upb.iaofu.reviewer.session.Submission;
import ro.upb.iaofu.reviewer.session.SubmissionRepository;

/** Runs against H2 so the hint log is checked through the real schema. */
@SpringBootTest
@Transactional
class ObservationServiceTest {

    @Autowired
    ObservationService service;
    @Autowired
    ObservationRepository observations;
    @Autowired
    HintRevealRepository reveals;
    @Autowired
    SessionRepository sessions;
    @Autowired
    SubmissionRepository submissions;

    private Submission submission;

    @BeforeEach
    void setUp() {
        Session session = sessions.save(new Session("two-sum", Mode.PROPOSED, null));
        submission = new Submission(session.getId(), 1, "code");
        submission.setReport("{}", 0, 0, "ok", null);
        submission.setLlmStatus("ok");
        submissions.save(submission);
    }

    private Observation observation(boolean shown) {
        Observation o = new Observation(submission.getId(), "edge_case", 4, "{\"nums\":[3,2,4],\"target\":6}",
                "risc", "[\"nivel 1\",\"nivel 2\",\"nivel 3\"]");
        o.setOutputs("[0,0]", "[1,2]");
        observations.save(o);
        if (shown) {
            service.show(List.of(o));
        }
        return o;
    }

    @Test
    void onlyLevelOneIsVisibleAtFirst() {
        Observation o = observation(true);

        ObservationView view = service.views(submission.getId()).getFirst();

        assertThat(view.hints()).extracting(ObservationView.Hint::text).containsExactly("nivel 1");
        assertThat(view.levelsAvailable()).isEqualTo(3);
        assertThat(view.evidence().input().toString()).isEqualTo("{\"nums\":[3,2,4],\"target\":6}");
        assertThat(view.evidence().actual().toString()).isEqualTo("[0,0]");
        assertThat(reveals.findByObservationIdIn(List.of(o.getId()))).extracting(HintReveal::getLevel)
                .containsExactly(1);
    }

    @Test
    void levelsUnlockInOrderAndAreLogged() {
        Observation o = observation(true);

        assertThat(service.nextHint(o.getId()).text()).isEqualTo("nivel 2");
        assertThat(service.nextHint(o.getId()).level()).isEqualTo(3);
        assertThatThrownBy(() -> service.nextHint(o.getId())).isInstanceOf(ConflictException.class);

        assertThat(service.views(submission.getId()).getFirst().hints()).hasSize(3);
        assertThat(reveals.findByObservationIdIn(List.of(o.getId()))).extracting(HintReveal::getLevel)
                .containsExactlyInAnyOrder(1, 2, 3);
    }

    @Test
    void hiddenOrRejectedObservationsAreNotReachable() {
        Observation hidden = observation(false);

        assertThatThrownBy(() -> service.nextHint(hidden.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.nextHint(UUID.randomUUID())).isInstanceOf(NotFoundException.class);
        assertThat(service.views(submission.getId())).isEmpty();
    }

    @Test
    void latestFeedbackWins() {
        Observation o = observation(true);

        service.feedback(o.getId(), "useful");
        service.feedback(o.getId(), "false");

        assertThat(service.views(submission.getId()).getFirst().verdict()).isEqualTo("false");
        assertThatThrownBy(() -> service.feedback(o.getId(), "maybe")).isInstanceOf(IllegalArgumentException.class);
    }

    private Observation shownInNextVersion(int version, String type, int line) {
        Submission next = new Submission(submission.getSessionId(), version, "code v" + version);
        next.setReport("{}", 0, 0, "ok", null);
        next.setLlmStatus("ok");
        submissions.save(next);
        Observation o = new Observation(next.getId(), type, line, "{\"nums\":[3,3],\"target\":6}", "risc",
                "[\"nou 1\",\"nou 2\",\"nou 3\"]");
        observations.save(o);
        service.show(List.of(o));
        return o;
    }

    @Test
    void unlockedLevelsCarryOverWhenTheSameProblemPersists() {
        Observation first = observation(true);
        service.nextHint(first.getId());

        Observation again = shownInNextVersion(2, "edge_case", 5);

        ObservationView view = service.views(again.getSubmissionId()).getFirst();
        assertThat(view.hints()).extracting(ObservationView.Hint::text).containsExactly("nou 1", "nou 2");
        assertThat(view.continued()).isTrue();
        // the carried level is logged apart, so it is not counted as asked for again
        assertThat(reveals.findByObservationIdIn(List.of(again.getId())))
                .extracting(HintReveal::getLevel, HintReveal::isCarriedOver)
                .containsExactlyInAnyOrder(tuple(1, false), tuple(2, true));
        assertThat(service.nextHint(again.getId()).level()).isEqualTo(3);
    }

    @Test
    void anotherTypeStartsAtLevelOne() {
        service.nextHint(observation(true).getId());

        Observation otherType = shownInNextVersion(2, "efficiency", 4);

        ObservationView view = service.views(otherType.getSubmissionId()).getFirst();
        assertThat(view.hints()).hasSize(1);
        assertThat(view.continued()).isFalse();
    }

    @Test
    void aProblemElsewhereInTheCodeStartsAtLevelOne() {
        service.nextHint(observation(true).getId());

        Observation farAway = shownInNextVersion(2, "edge_case", 4 + ObservationService.SAME_PROBLEM_LINE_DISTANCE + 1);

        assertThat(service.views(farAway.getSubmissionId()).getFirst().hints()).hasSize(1);
    }

    @Test
    void efficiencyEvidenceIsADescription() {
        Observation o = new Observation(submission.getId(), "efficiency", 3, null, "risc",
                "[\"a\",\"b\",\"c\"]");
        o.setOutputs("\"La n = 10 000 depășește 1000 ms.\"", null);
        observations.save(o);
        service.show(List.of(o));

        ObservationView.Evidence evidence = service.views(submission.getId()).getFirst().evidence();

        assertThat(evidence.description()).isEqualTo("La n = 10 000 depășește 1000 ms.");
        assertThat(evidence.input()).isNull();
    }
}
