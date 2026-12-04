package sg.isc.registration.registration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;
import sg.isc.registration.course.Course;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.session.ExamSession;

@Entity
@Table(name = "registration")
public class Registration {

    public enum Status {
        PENDING,
        SCHEDULED,
        PASSED,
        FAILED,
        ABSENT,
        CANCELLED;

        public static final Set<Status> OPEN = EnumSet.of(PENDING, SCHEDULED);
    }

    public enum Result {
        PASS,
        FAIL,
        ABSENT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id")
    private Participant participant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_session_id")
    private ExamSession examSession;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Column(name = "attempt_no", nullable = false)
    private int attemptNo = 1;

    private String remarks;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Result result;

    @Column(name = "assessor_remarks")
    private String assessorRemarks;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt = LocalDateTime.now();

    @Column(name = "result_recorded_at")
    private LocalDateTime resultRecordedAt;

    @Version
    private int version;

    public Long getId() {
        return id;
    }

    public Participant getParticipant() {
        return participant;
    }

    public void setParticipant(Participant participant) {
        this.participant = participant;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public ExamSession getExamSession() {
        return examSession;
    }

    public void setExamSession(ExamSession examSession) {
        this.examSession = examSession;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public int getAttemptNo() {
        return attemptNo;
    }

    public void setAttemptNo(int attemptNo) {
        this.attemptNo = attemptNo;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Result getResult() {
        return result;
    }

    public void setResult(Result result) {
        this.result = result;
    }

    public String getAssessorRemarks() {
        return assessorRemarks;
    }

    public void setAssessorRemarks(String assessorRemarks) {
        this.assessorRemarks = assessorRemarks;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public LocalDateTime getResultRecordedAt() {
        return resultRecordedAt;
    }

    public void setResultRecordedAt(LocalDateTime resultRecordedAt) {
        this.resultRecordedAt = resultRecordedAt;
    }
}
