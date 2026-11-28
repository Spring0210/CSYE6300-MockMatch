# MockMatch: Mock Interview Matching Platform (Milestone 1)

CSYE 6300 Software Design Patterns, final project, Milestone 1.

MockMatch pairs job candidates who want to practise interviews with experienced engineers who
volunteer as mock interviewers. Milestone 1 is a working command-line application covering
registration, availability, interview requests, pluggable matching, and the full interview-session lifecycle.

## Requirements

| Tool | Version | Notes |
|------|---------|-------|
| JDK  | 17 or newer | Tested with Temurin 25. `java -version` to check. |
| Maven | 3.8+ (optional) | Only needed for the Maven build and the unit tests. |

There are no runtime dependencies. JUnit 5 is used for tests only and is downloaded by Maven.
No database, network access, or API keys are needed.

## Option A: Run with only a JDK (no Maven)

```bash
./run.sh --demo     # scripted walkthrough of every Milestone 1 feature (recommended first)
./run.sh            # interactive menu, pre-loaded with sample users and availability
./run.sh --empty    # interactive menu with no sample data
```

On Windows (or without bash):

```bash
mkdir out
javac --release 17 -d out $(find src/main/java -name "*.java")    # PowerShell: see note below
java -cp out com.mockmatch.app.Main --demo
```

PowerShell users can compile with
`javac --release 17 -d out (Get-ChildItem -Recurse src/main/java -Filter *.java).FullName`.

## Option B: Build with Maven

```bash
mvn clean package            # compiles, runs 27 unit tests, builds the jar
java -jar target/mockmatch-1.0.0-M1.jar --demo
java -jar target/mockmatch-1.0.0-M1.jar
mvn test                     # tests only
```

## Using the interactive menu

The app starts with sample data:

* Interviewers: I-001 Priya Raman (Senior, Amazon), I-002 Marcus Lee (Mid, Google),
  I-003 Elena Garcia (Staff, Netflix), I-004 Wei Zhang (Staff, Microsoft).
* Candidates: C-001 Alex Chen (Junior), C-002 Sam Patel (Mid), C-003 Jordan Kim (Senior).
* Open slots: 7–11 Dec 2026.

A typical session:

1. `4` Create interview request: candidate `C-001`, type `CODING`, slots `2026-12-07 19:00, 2026-12-09 20:00`.
2. `6` Matching strategy: try `balanced`, `skill-first` and `earliest-slot`.
3. `7` Find & book a match: request `R-001`, then pick a proposal number.
4. `8` Session action: `S-001`, then `confirm`, then `start`, then `complete` (or `decline` / `cancel`).
5. `9` List sessions to see each session's state-transition history.

Times use the format `yyyy-MM-dd HH:mm`. Each slot lasts 60 minutes.

## Project layout

```
src/main/java/com/mockmatch/
  app/          Main (CLI), DemoScenario (--demo), DemoData (seed), Platform (wiring)
  factory/      Factory Method: UserFactory, CandidateFactory, InterviewerFactory, RegistrationForm
  model/        User, Candidate, Interviewer, InterviewRequest (+Builder), TimeSlot, enums
  matching/     Strategy: MatchingStrategy, BalancedStrategy, SkillFirstStrategy, EarliestSlotStrategy
  mediator/     Mediator: MatchmakingMediator, InterviewMatchmaker
  session/      State: InterviewSession, SessionState + 5 concrete states
  repository/   PlatformRepository (in-memory storage)
  util/         IdGenerator
src/test/java/com/mockmatch/   27 JUnit 5 tests, one class per pattern
docs/          Milestone 1 document (PDF + HTML source)
```

## Design patterns in Milestone 1

| Pattern | Where | Purpose |
|---------|-------|---------|
| Factory Method | `factory/UserFactory` | Shared registration steps; each subclass creates its own `User` type |
| Builder | `model/InterviewRequest.Builder` | Builds a request with many optional fields and validates it once |
| Strategy | `matching/*Strategy` | Swappable ranking policies, changeable at runtime |
| Mediator | `mediator/InterviewMatchmaker` | Single coordination hub; users and sessions never touch each other directly |
| State | `session/*State` | Session lifecycle; illegal actions are rejected by the current state |

## Regenerating the document and the submission zip

```bash
# 1. put your group number / member names / contributions at the top of docs/build_doc.py
python3 docs/build_doc.py     # regenerates UML SVGs, docs/Milestone1_Document.html and .pdf (needs Chrome or Edge)
./make_zip.sh 4               # -> Group4_Milestone1.zip (source + README + PDF)
```
