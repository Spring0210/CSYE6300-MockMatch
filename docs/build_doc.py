"""Builds the Milestone 1 document.

    python3 docs/build_doc.py

1. Edit GROUP / TEAM below.
2. Run the script: it regenerates the UML diagrams, writes docs/Milestone1_Document.html
   and prints it to docs/Milestone1_Document.pdf with headless Google Chrome (or Edge).
"""
import shutil
import subprocess
import sys
from html import escape
from pathlib import Path

# ----------------------------------------------------------------------------- EDIT ME
GROUP = "Group [#]"
TEAM = [
    # (member name, contribution)
    ("[Member 1]", "Factory Method (UserFactory hierarchy) and Builder (InterviewRequest.Builder); "
                   "domain model (User, Candidate, Interviewer, TimeSlot); UserFactoryTest, InterviewRequestBuilderTest."),
    ("[Member 2]", "Strategy pattern: MatchingStrategy, MatchMetrics and the three strategies; "
                   "eligibility rules; MatchingStrategyTest."),
    ("[Member 3]", "Mediator pattern: MatchmakingMediator / InterviewMatchmaker, PlatformRepository; "
                   "command-line interface (Main) and demo data; MatchmakingMediatorTest."),
    ("[Member 4]", "State pattern: InterviewSession and the five session states; SessionStateTest; "
                   "UML class and state diagrams, README and this document."),
]
# -------------------------------------------------------------------------------------

DOCS = Path(__file__).parent
DIAGRAMS = DOCS / "diagrams"


def code(src: str, lang="java") -> str:
    return f'<pre class="code"><code>{escape(src.strip(chr(10)))}</code></pre>'


SNIPPETS = {
    "factory": r'''
public abstract class UserFactory {
    public static UserFactory forType(UserType type, IdGenerator ids) {
        return switch (type) {
            case CANDIDATE   -> new CandidateFactory(ids);
            case INTERVIEWER -> new InterviewerFactory(ids);
        };
    }

    /** Fixed registration algorithm shared by every user type. */
    public final User register(RegistrationForm form) {
        // ... validate name, email, level, skills (common rules) ...
        validateSpecific(form);                       // hook
        return createUser(ids.next(idPrefix()), form); // factory method
    }

    protected abstract User createUser(String id, RegistrationForm form);
    protected abstract void validateSpecific(RegistrationForm form);
    protected abstract String idPrefix();
}

public class InterviewerFactory extends UserFactory {
    @Override
    protected User createUser(String id, RegistrationForm f) {
        return new Interviewer(id, f.name(), f.email(), f.level(), f.skills(),
                f.company(), f.yearsExperience(), f.supportedTypes());
    }
    @Override
    protected void validateSpecific(RegistrationForm f) {
        if (f.yearsExperience() < 1)
            throw new IllegalArgumentException("Interviewers need at least 1 year of experience");
    }
    @Override protected String idPrefix() { return "I"; }
}
''',
    "builder": r'''
// Client code (DemoScenario / CLI): readable, order-independent construction
InterviewRequest request = mediator.submitRequest(
        mediator.newRequest("C-001")                 // Builder pre-filled with the candidate
                .type(InterviewType.CODING)
                .skill("Java").skill("Algorithms")
                .preferredSlot(TimeSlot.parse("2026-12-07 19:00"))
                .preferredSlot(TimeSlot.parse("2026-12-09 20:00"))
                .notes("Preparing for new-grad backend loops"));

// InterviewRequest.Builder
public Builder validate() {
    if (candidate == null)          throw new IllegalStateException("... needs a candidate");
    if (type == null)               throw new IllegalStateException("... needs an interview type");
    if (preferredSlots.isEmpty())   throw new IllegalStateException("... needs at least one slot");
    return this;
}

public InterviewRequest build() {
    validate();
    return new InterviewRequest(this);   // private constructor: the only way in
}

private InterviewRequest(Builder b) {
    // optional fields fall back to sensible defaults taken from the candidate
    this.targetLevel    = b.targetLevel != null ? b.targetLevel : b.candidate.getLevel();
    this.requiredSkills = b.requiredSkills.isEmpty() ? b.candidate.getSkills() : b.requiredSkills;
    ...
}
''',
    "strategy": r'''
public interface MatchingStrategy {
    String name();
    double score(InterviewRequest request, Interviewer interviewer, TimeSlot slot);
}

public class BalancedStrategy implements MatchingStrategy {      // default
    public double score(InterviewRequest r, Interviewer i, TimeSlot slot) {
        return 100 * (0.5 * MatchMetrics.skillCoverage(r, i)
                    + 0.3 * MatchMetrics.levelFit(r, i)
                    + 0.2 * MatchMetrics.earliness(r, slot));
    }
}

public class SkillFirstStrategy implements MatchingStrategy {
    public double score(InterviewRequest r, Interviewer i, TimeSlot slot) {
        return 100 * MatchMetrics.skillCoverage(r, i) + MatchMetrics.earliness(r, slot);
    }
}

// Context (inside the mediator): the workflow never changes, only the policy does
mediator.setMatchingStrategy(new EarliestSlotStrategy());
... .map(slot -> new MatchProposal(interviewer, slot,
                     strategy.score(request, interviewer, slot), ...))
''',
    "mediator": r'''
public class InterviewMatchmaker implements MatchmakingMediator, SessionEventListener {

    public InterviewSession book(String requestId, MatchProposal proposal) {
        InterviewRequest request = repo.request(requestId);
        // coordination rules live here, not in Candidate / Interviewer / Session
        if (activeSlotsOf(request.getCandidate()).contains(proposal.slot()))
            throw new IllegalStateException("candidate is already booked at " + proposal.slot());
        proposal.interviewer().reserve(proposal.slot());
        InterviewSession session = new InterviewSession(ids.next("S"), request,
                proposal.interviewer(), proposal.slot(), proposal.score(),
                this);                                    // mediator listens to the session
        request.setStatus(RequestStatus.MATCHED);
        repo.save(session);
        return session;
    }

    public void decline(String sessionId, String interviewerId, String reason) {
        InterviewSession s = repo.session(sessionId);
        requireInterviewer(s, interviewerId);
        s.decline(reason);
        s.getRequest().excludeInterviewer(s.getInterviewer().getId()); // never re-propose
    }

    /** Colleagues (sessions) report changes; the mediator updates everyone else. */
    @Override
    public void onSessionStateChanged(InterviewSession s, SessionStatus from, SessionStatus to) {
        switch (to) {
            case CANCELLED -> {
                s.getInterviewer().release(s.getSlot());       // slot back on the calendar
                s.getRequest().setStatus(RequestStatus.OPEN);  // can be re-matched
            }
            case COMPLETED -> s.getRequest().setStatus(RequestStatus.FULFILLED);
            default -> { }
        }
    }
}
''',
    "state": r'''
public interface SessionState {
    SessionStatus status();

    // Every action is illegal unless a concrete state overrides it.
    default void confirm(InterviewSession s) {
        throw new InvalidTransitionException(status(), "confirm");
    }
    default void start(InterviewSession s) {
        throw new InvalidTransitionException(status(), "start");
    }
    // ... decline(), complete() and cancel() have the same shape
}

public class ScheduledState implements SessionState {
    public SessionStatus status() { return SessionStatus.SCHEDULED; }

    public void start(InterviewSession s) {
        s.transitionTo(new InProgressState(), "Interview started");
    }
    public void cancel(InterviewSession s, String reason) {
        s.transitionTo(new CancelledState(), "Cancelled: " + reason);
    }
    // confirm(), decline(), complete() are not legal here -> inherited defaults throw
}

public class InterviewSession {                       // the Context
    private SessionState state = new PendingConfirmationState();

    public void start()    { state.start(this); }
    public void complete() { state.complete(this); }
    ...
    void transitionTo(SessionState next, String note) {
        SessionStatus from = state.status();
        state = next;
        history.add(new Transition(from, next.status(), note, LocalDateTime.now()));
        listener.onSessionStateChanged(this, from, next.status()); // tell the mediator
    }
}
''',
}

SAMPLE_RUN = r'''
$ ./run.sh --demo
=== 3. STRATEGY - same request, three ranking policies ===
  Strategy 'skill-first' (Best skill coverage wins; earliest slot breaks ties)
     100.3  I-004 Wei Zhang      @ 2026-12-09 20:00 (60m)  shared=[algorithms, java]
     51.0   I-001 Priya Raman    @ 2026-12-07 19:00 (60m)  shared=[java]
  Strategy 'earliest-slot' (Earliest preferred slot wins; skill coverage breaks ties)
     100.5  I-001 Priya Raman    @ 2026-12-07 19:00 (60m)  shared=[java]
     100.5  I-002 Marcus Lee     @ 2026-12-07 19:00 (60m)  shared=[algorithms]
  Strategy 'balanced' (50% skills, 30% level fit, 20% slot preference)
     75.0   I-002 Marcus Lee     @ 2026-12-07 19:00 (60m)  shared=[algorithms]
     73.2   I-004 Wei Zhang      @ 2026-12-09 20:00 (60m)  shared=[algorithms, java]

=== 4. MEDIATOR - booking the balanced winner ===
  Marcus Lee open slots before: [2026-12-07 19:00 (60m), 2026-12-10 18:00 (60m)]
  Booked S-001 PENDING_CONFIRMATION CODING: Alex Chen <-> Marcus Lee @ 2026-12-07 19:00
  Marcus Lee open slots after:  [2026-12-10 18:00 (60m)]  booked: [2026-12-07 19:00 (60m)]

=== 5. STATE - session lifecycle ===
  After confirm: SCHEDULED
  Illegal action rejected by ScheduledState: Cannot complete a session that is SCHEDULED
     NEW -> PENDING_CONFIRMATION : Match proposed
     PENDING_CONFIRMATION -> SCHEDULED : Interviewer confirmed
     SCHEDULED -> IN_PROGRESS : Interview started
     IN_PROGRESS -> COMPLETED : Interview completed
  Request status is now FULFILLED
'''


def pattern_section(num, title, problem, solution, roles, snippet_key, files, extra=""):
    rows = "".join(f"<tr><td>{escape(r)}</td><td><code>{escape(c)}</code></td></tr>" for r, c in roles)
    return f"""
<section class="pattern">
  <h3>{num} {escape(title)}</h3>
  <p><b>Problem it solves here.</b> {problem}</p>
  <p><b>How we applied it.</b> {solution}</p>
  <table class="roles"><thead><tr><th>Pattern role</th><th>Our class</th></tr></thead><tbody>{rows}</tbody></table>
  <p class="files">Source: {files}</p>
  {extra}
  {code(SNIPPETS[snippet_key])}
</section>"""


def build_html() -> str:
    class_svg = (DIAGRAMS / "class_diagram.svg").read_text()
    state_svg = (DIAGRAMS / "state_diagram.svg").read_text()
    team_rows = "".join(f"<tr><td>{escape(n)}</td><td>{escape(c)}</td></tr>" for n, c in TEAM)

    patterns = "".join([
        pattern_section("5.1", "Factory Method (creational)",
            "The platform has two kinds of users with different data and different validation rules. "
            "If the CLI or the mediator called <code>new Candidate(...)</code> / <code>new Interviewer(...)</code> "
            "directly, registration logic would be duplicated and every new user type would require edits in several places.",
            "<code>UserFactory.register()</code> is a fixed, <code>final</code> algorithm (validate common fields, run the "
            "type-specific hook, assign an id). The single step that varies, which concrete class to instantiate, is the "
            "abstract factory method <code>createUser()</code>, implemented by <code>CandidateFactory</code> and "
            "<code>InterviewerFactory</code>. Callers only ever receive a <code>User</code>. Adding an <code>Admin</code> "
            "user in Milestone 2 means adding one factory class.",
            [("Creator", "UserFactory"), ("Concrete creators", "CandidateFactory, InterviewerFactory"),
             ("Product", "User"), ("Concrete products", "Candidate, Interviewer")],
            "factory", "<code>com.mockmatch.factory</code>"),
        pattern_section("5.2", "Builder (creational)",
            "An interview request has two mandatory fields (candidate, interview type), at least one preferred slot, "
            "and several optional fields (target level, skills to practise, notes). A telescoping constructor would be "
            "unreadable, and setters would allow half-initialised, invalid requests to exist.",
            "<code>InterviewRequest</code> has a private constructor and a nested static <code>Builder</code> with a "
            "fluent API. <code>validate()</code> enforces the business rules once and <code>build()</code> is the only way "
            "to obtain an instance; omitted optional fields default to the candidate's own level and skills. The mediator "
            "validates <i>before</i> assigning an id, so a rejected request never consumes a request number.",
            [("Builder", "InterviewRequest.Builder"), ("Product", "InterviewRequest"),
             ("Director / client", "InterviewMatchmaker.newRequest() / submitRequest(), Main, DemoScenario")],
            "builder", "<code>com.mockmatch.model.InterviewRequest</code>"),
        pattern_section("5.3", "Strategy (behavioral)",
            "Different candidates want different things from a match: the best skill overlap, the soonest possible "
            "slot, or a balanced choice. Hard-coding one ranking formula (or a big <code>if/else</code> on a mode flag) "
            "inside the matching loop would make every new policy a risky edit to core logic.",
            "The mediator applies the <i>hard</i> eligibility rules itself (interview type supported, interviewer level "
            "&ge; target level, at least one shared skill, a common free slot, no double-booking, interviewer has not "
            "declined this request). It then delegates <i>ranking</i> to the current <code>MatchingStrategy</code>, which "
            "can be swapped at runtime (menu option 6). The sample run shows the same request producing three different "
            "winners under the three strategies.",
            [("Strategy", "MatchingStrategy"),
             ("Concrete strategies", "BalancedStrategy, SkillFirstStrategy, EarliestSlotStrategy"),
             ("Context", "InterviewMatchmaker (field: strategy)"), ("Shared helper", "MatchMetrics")],
            "strategy", "<code>com.mockmatch.matching</code>"),
        pattern_section("5.4", "Mediator (behavioral)",
            "Booking an interview touches many objects: the interviewer's calendar, the candidate's other sessions, "
            "the request status, and the session itself. If these objects called each other directly (e.g. a session "
            "freeing an interviewer's slot, or a candidate checking interviewers' calendars), the model would become a "
            "tangle of many-to-many dependencies.",
            "<code>InterviewMatchmaker</code> is the single hub. All user actions (register, add availability, submit "
            "request, find/book match, confirm, decline, start, complete, cancel) go through the "
            "<code>MatchmakingMediator</code> interface. Sessions report state changes back to the mediator through "
            "<code>SessionEventListener</code>, and the mediator reacts: on cancellation it releases the slot and "
            "reopens the request; on completion it marks the request fulfilled; on decline it excludes that interviewer "
            "from future proposals. The mediator also enforces authorisation (only the assigned interviewer may confirm; "
            "only participants may cancel).",
            [("Mediator", "MatchmakingMediator"), ("Concrete mediator", "InterviewMatchmaker"),
             ("Colleagues", "Candidate, Interviewer, InterviewRequest, InterviewSession"),
             ("Colleague-to-mediator channel", "SessionEventListener")],
            "mediator", "<code>com.mockmatch.mediator</code>"),
        pattern_section("5.5", "State (behavioral)",
            "A session's allowed actions depend on its stage: a pending session can be confirmed or declined, a "
            "scheduled one can be started or cancelled, an in-progress one can only be completed, and completed / "
            "cancelled sessions are final. Encoding this with a status enum and <code>switch</code> statements in every "
            "method is error-prone and grows with each new state.",
            "Each stage is its own class implementing <code>SessionState</code>. The interface's default methods throw "
            "<code>InvalidTransitionException</code>, so each state overrides <i>only</i> the transitions it allows. "
            "<code>InterviewSession</code> (the context) delegates every action to its current state, records an audit "
            "trail of transitions, and notifies the mediator. The state diagram below shows the complete lifecycle.",
            [("State", "SessionState"),
             ("Concrete states", "PendingConfirmationState, ScheduledState, InProgressState, CompletedState, CancelledState"),
             ("Context", "InterviewSession")],
            "state", "<code>com.mockmatch.session</code>",
            extra=f'<div class="state">{state_svg}</div>'),
    ])

    return f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<title>MockMatch – Milestone 1</title>
<style>
  @page {{ size: letter; margin: 0.7in 0.75in; }}
  @page wide {{ size: letter landscape; margin: 0.45in; }}
  :root {{ --ink:#1d2330; --muted:#5b6475; --accent:#2f5d9e; --line:#d9dee7; --soft:#f5f7fa; }}
  html {{ -webkit-print-color-adjust: exact; print-color-adjust: exact; }}
  body {{ font-family: 'Helvetica Neue', Arial, sans-serif; color: var(--ink); background:#fff;
          font-size: 10.5pt; line-height: 1.45; margin: 0; }}
  h1 {{ font-size: 22pt; margin: 0 0 4px; color: var(--accent); }}
  h2 {{ font-size: 14pt; color: var(--accent); border-bottom: 2px solid var(--accent);
        padding-bottom: 3px; margin: 22px 0 10px; break-after: avoid; }}
  h3 {{ font-size: 11.5pt; margin: 16px 0 6px; break-after: avoid; }}
  p {{ margin: 6px 0; }}
  code {{ font-family: Menlo, Consolas, monospace; font-size: 9pt; background: var(--soft);
          padding: 0 3px; border-radius: 3px; }}
  pre.code {{ font-family: Menlo, Consolas, monospace; font-size: 8pt; line-height: 1.38;
              background: #f6f8fb; border: 1px solid var(--line); border-left: 3px solid var(--accent);
              padding: 8px 10px; margin: 8px 0 4px; white-space: pre-wrap; break-inside: auto; }}
  pre.code code {{ background: none; padding: 0; font-size: inherit; }}
  table {{ border-collapse: collapse; width: 100%; margin: 8px 0; font-size: 9.5pt; }}
  th, td {{ border: 1px solid var(--line); padding: 5px 8px; text-align: left; vertical-align: top; }}
  th {{ background: #eef2f8; }}
  table.roles {{ width: auto; min-width: 70%; }}
  table.roles td:first-child {{ white-space: nowrap; }}
  .meta td:first-child {{ width: 32%; font-weight: 600; background: #f7f9fc; }}
  .cover {{ border-bottom: 3px solid var(--accent); padding-bottom: 10px; margin-bottom: 8px; }}
  .subtitle {{ color: var(--muted); font-size: 11.5pt; }}
  .files {{ color: var(--muted); font-size: 9pt; margin: 2px 0 0; }}
  .wide {{ page: wide; break-before: page; }}
  .wide svg {{ width: 8.85in; height: auto; display: block; margin: 0 auto; }}
  .state svg {{ width: 100%; height: auto; display: block; margin-top: 6px; }}
  .legend {{ font-size: 8.5pt; color: var(--muted); }}
  .pattern {{ break-inside: auto; }}
  .done {{ color: #2b7a3d; font-weight: 700; }}
  .tag {{ display:inline-block; font-size: 8pt; padding: 0 6px; border-radius: 8px;
          background:#eef2f8; color: var(--accent); font-weight:600; }}
  ul {{ margin: 4px 0 6px 18px; padding: 0; }}
  li {{ margin: 2px 0; }}
</style></head>
<body>

<div class="cover">
  <h1>MockMatch: Mock Interview Matching Platform</h1>
  <div class="subtitle">CSYE 6300 Software Design Patterns · Final Project · Milestone 1</div>
</div>

<h2>1. Project Group</h2>
<table class="meta">
  <tr><td>Group number / name</td><td>{escape(GROUP)}</td></tr>
  <tr><td>Members</td><td>{escape(", ".join(n for n, _ in TEAM))}</td></tr>
</table>

<h2>2. Project Topic</h2>
<table class="meta">
  <tr><td>Project name</td><td><b>MockMatch</b></td></tr>
  <tr><td>Topic</td><td>A peer mock-interview matching platform that pairs job candidates with experienced
      engineers for coding, system-design and behavioral practice interviews.</td></tr>
  <tr><td>Milestone 1 deliverable</td><td>Runnable Java command-line application (interactive menu + scripted demo)
      implementing <b>5 design patterns</b>, with 27 passing JUnit tests.</td></tr>
</table>

<h2>3. Problem Statement</h2>
<p>Candidates preparing for technical interviews benefit most from realistic practice with experienced engineers,
but finding a suitable mock interviewer today relies on personal networks, social-media posts and long email threads.
A good match depends on several factors at once: the interview type (coding, system design or behavioral), the
skills being practised, the gap between the interviewer's seniority and the candidate's target level, and an
overlapping time slot. Coordinating these manually leads to poor matches, double-booked calendars, and sessions that
silently fall through when someone declines or cancels. MockMatch addresses this by letting candidates submit
structured interview requests and letting interviewers publish their availability, then ranking eligible
interviewers with a configurable matching policy. The platform also manages each session's full lifecycle (proposal,
confirmation, interview, completion or cancellation) and keeps every participant's calendar and request status consistent.</p>

<h2>4. UML Diagrams</h2>
<p>The class diagram (next page, landscape) shows the high-level classes, their key attributes and operations, and
their relationships. Classes are grouped by the design pattern they participate in (coloured regions). The lifecycle
that the State pattern implements for <code>InterviewSession</code> is shown as a UML state diagram in section 5.5.</p>
<p class="legend">Notation: solid line + hollow triangle = inheritance; dashed line + hollow triangle = interface
realization; filled diamond = composition; hollow diamond = aggregation; open arrow = association / navigability;
dashed open arrow = dependency; circle-plus = nested class. Enums (<code>Level</code>, <code>InterviewType</code>,
<code>UserType</code>, <code>RequestStatus</code>, <code>SessionStatus</code>) are shown as attribute types.</p>
<div class="wide">
  <h3 style="margin:0 0 4px">Class diagram</h3>
  {class_svg}
</div>

<h2 style="break-before: page">5. Design Patterns Implemented in Milestone 1</h2>
<p>Milestone 1 implements two creational patterns and three behavioral patterns. Together they form the core
workflow: <b>register</b> (Factory Method) &rarr; <b>request</b> (Builder) &rarr; <b>rank</b> (Strategy) &rarr;
<b>book and coordinate</b> (Mediator) &rarr; <b>run the session lifecycle</b> (State). Snippets are taken from the
submitted source and lightly trimmed (marked <code>...</code>).</p>
<table>
  <thead><tr><th>Pattern</th><th>Category</th><th>Where</th><th>One-line purpose</th></tr></thead>
  <tbody>
    <tr><td>Factory Method</td><td>Creational</td><td><code>factory.UserFactory</code></td><td>Shared registration algorithm; subclasses decide which User to create</td></tr>
    <tr><td>Builder</td><td>Creational</td><td><code>model.InterviewRequest.Builder</code></td><td>Readable, validated construction of requests with many optional fields</td></tr>
    <tr><td>Strategy</td><td>Behavioral</td><td><code>matching.*Strategy</code></td><td>Interchangeable match-ranking policies, selectable at runtime</td></tr>
    <tr><td>Mediator</td><td>Behavioral</td><td><code>mediator.InterviewMatchmaker</code></td><td>Central coordination; users, requests and sessions never reference each other directly</td></tr>
    <tr><td>State</td><td>Behavioral</td><td><code>session.*State</code></td><td>Session lifecycle with illegal transitions rejected by the state objects</td></tr>
  </tbody>
</table>
{patterns}

<h3>5.6 Sample run (excerpt of <code>./run.sh --demo</code>)</h3>
{code(SAMPLE_RUN)}

<h2>6. Tech Stack</h2>
<table>
  <thead><tr><th>Area</th><th>Milestone 1</th><th>Planned for Milestone 2</th></tr></thead>
  <tbody>
    <tr><td>Language</td><td>Java 17 (compiled with <code>--release 17</code>; tested on JDK 25)</td><td>Java 17</td></tr>
    <tr><td>Build</td><td>Maven 3.9 (<code>pom.xml</code>); <code>run.sh</code> builds with plain <code>javac</code> (no Maven needed)</td><td>Maven</td></tr>
    <tr><td>Testing</td><td>JUnit 5.11: 27 tests, one test class per pattern</td><td>JUnit 5 + additional integration tests</td></tr>
    <tr><td>User interface</td><td>Interactive command-line menu + scripted demo (<code>--demo</code>)</td><td>REST API (Spring Boot 3) with a lightweight web front end</td></tr>
    <tr><td>Persistence</td><td>In-memory <code>PlatformRepository</code></td><td>JSON-file / H2 database repository behind the same interface</td></tr>
    <tr><td>Tooling</td><td>Git + GitHub, Python script for UML (SVG) generation</td><td>Same</td></tr>
  </tbody>
</table>
<p>The application has no runtime dependencies and needs no network, database or API keys. Build and run steps are
in <code>README.md</code>.</p>

<h2>7. Functionalities Implemented in Milestone 1</h2>
<table>
  <thead><tr><th style="width:28%">Feature</th><th>Details</th><th style="width:15%">Pattern</th></tr></thead>
  <tbody>
    <tr><td>User registration</td><td>Register candidates (target role) and interviewers (company, experience, supported interview types) with validation: valid email, unique email, at least one skill, interviewers need &ge; 1 year of experience.</td><td>Factory Method</td></tr>
    <tr><td>Interviewer availability</td><td>Interviewers publish 60-minute time slots; booked slots are tracked separately and cannot be re-added.</td><td>-</td></tr>
    <tr><td>Interview requests</td><td>Candidates create CODING / SYSTEM_DESIGN / BEHAVIORAL requests with target level, skills, preferred slots and notes; sensible defaults; duplicate open requests of the same type are rejected.</td><td>Builder</td></tr>
    <tr><td>Eligibility filtering</td><td>Interview type supported, interviewer level &ge; target level, at least one shared skill, common free slot, no candidate double-booking, interviewers who declined are excluded.</td><td>Mediator</td></tr>
    <tr><td>Ranked matching</td><td>Top-N proposals (one per interviewer, with that interviewer's best slot) ranked by the selected policy: balanced, skill-first, or earliest-slot. Policy switchable at runtime.</td><td>Strategy</td></tr>
    <tr><td>Booking and auto-match</td><td>Book a chosen proposal or auto-book the best one; the slot is reserved and the request becomes MATCHED.</td><td>Mediator</td></tr>
    <tr><td>Session lifecycle</td><td>Confirm / decline (interviewer only), start, complete, cancel (participants only); illegal transitions rejected with a clear message; full transition history with timestamps.</td><td>State</td></tr>
    <tr><td>Consistency on change</td><td>Cancel/decline releases the interviewer's slot and reopens the request; completion marks the request FULFILLED.</td><td>Mediator + State</td></tr>
    <tr><td>CLI and demo</td><td>10-option interactive menu with sample data, plus a scripted walkthrough of every feature (<code>--demo</code>).</td><td>-</td></tr>
    <tr><td>Automated tests</td><td>27 JUnit 5 tests covering every pattern and the coordination rules (all passing).</td><td>-</td></tr>
  </tbody>
</table>

<h2>8. Functionalities Planned for Milestone 2</h2>
<table>
  <thead><tr><th style="width:28%">Feature</th><th>Details</th><th style="width:18%">Planned pattern</th></tr></thead>
  <tbody>
    <tr><td>Notifications and reminders</td><td>Candidates and interviewers subscribe to session events (proposed, confirmed, cancelled, 24-hour reminder) through pluggable channels (console, email stub, in-app inbox).</td><td>Observer</td></tr>
    <tr><td>Reschedule and undo</td><td>Book / reschedule / cancel encapsulated as command objects with an undo history ("undo last cancellation").</td><td>Command</td></tr>
    <tr><td>Interview feedback and ratings</td><td>Post-interview feedback forms that share a common flow but differ per interview type (coding rubric vs. system-design rubric vs. behavioral STAR rubric); ratings feed a new rating-aware matching strategy.</td><td>Template Method (+ Strategy)</td></tr>
    <tr><td>Request validation pipeline</td><td>Configurable checks before a request is accepted: profile completeness, weekly request limit, no-show history, blocked users.</td><td>Chain of Responsibility</td></tr>
    <tr><td>External integrations</td><td>Export sessions to calendar (.ics) and an AI interview-question generator behind a common interface, with an offline stub so the app still runs without API keys.</td><td>Adapter</td></tr>
    <tr><td>Persistence</td><td>Save and load users, requests and sessions (JSON file or H2) behind the existing repository interface.</td><td>Repository</td></tr>
    <tr><td>Web interface and reports</td><td>Spring Boot REST endpoints + simple web UI; statistics per interviewer (sessions completed, average rating, cancellation rate).</td><td>Facade</td></tr>
  </tbody>
</table>

<h2 style="break-before: auto">9. Team Contributions</h2>
<table style="break-inside: avoid">
  <thead><tr><th style="width:24%">Member name</th><th>Contribution</th></tr></thead>
  <tbody>{team_rows}</tbody>
</table>

</body></html>"""


def find_chrome():
    for p in ["/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
              "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge",
              shutil.which("google-chrome") or "", shutil.which("chromium") or "",
              shutil.which("chrome") or "", shutil.which("msedge") or ""]:
        if p and Path(p).exists():
            return p
    return None


def main():
    subprocess.run([sys.executable, str(DIAGRAMS / "gen_uml.py")], check=True)
    html_path = DOCS / "Milestone1_Document.html"
    pdf_path = DOCS / "Milestone1_Document.pdf"
    html_path.write_text(build_html(), encoding="utf-8")
    print("wrote", html_path)
    chrome = find_chrome()
    if not chrome:
        print("Chrome/Edge not found: open the HTML in a browser and use Print -> Save as PDF.")
        return
    subprocess.run([chrome, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    f"--print-to-pdf={pdf_path}", html_path.resolve().as_uri()],
                   check=True, stderr=subprocess.DEVNULL)
    print("wrote", pdf_path)


if __name__ == "__main__":
    main()
