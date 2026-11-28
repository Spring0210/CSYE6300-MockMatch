package com.mockmatch.app;

import com.mockmatch.factory.RegistrationForm;
import com.mockmatch.matching.BalancedStrategy;
import com.mockmatch.matching.EarliestSlotStrategy;
import com.mockmatch.matching.MatchProposal;
import com.mockmatch.matching.MatchingStrategy;
import com.mockmatch.matching.SkillFirstStrategy;
import com.mockmatch.mediator.MatchmakingMediator;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.Level;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.model.User;
import com.mockmatch.model.UserType;
import com.mockmatch.repository.PlatformRepository;
import com.mockmatch.session.InterviewSession;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Command-line entry point.
 * <pre>
 *   java -jar mockmatch.jar          interactive menu with sample data
 *   java -jar mockmatch.jar --empty  interactive menu, no sample data
 *   java -jar mockmatch.jar --demo   scripted walkthrough of every Milestone 1 feature
 * </pre>
 */
public final class Main {
    private static final List<MatchingStrategy> STRATEGIES =
            List.of(new BalancedStrategy(), new SkillFirstStrategy(), new EarliestSlotStrategy());

    private final Scanner in = new Scanner(System.in);
    private final MatchmakingMediator mediator;
    private final PlatformRepository repo;

    private Main(Platform platform) {
        this.mediator = platform.mediator();
        this.repo = platform.repository();
    }

    public static void main(String[] args) {
        List<String> flags = Arrays.asList(args);
        if (flags.contains("--demo")) {
            new DemoScenario(System.out).run();
            return;
        }
        Platform platform = new Platform();
        if (!flags.contains("--empty")) {
            DemoData.seed(platform.mediator());
        }
        new Main(platform).loop();
    }

    private void loop() {
        System.out.println("MockMatch - Mock Interview Matching Platform (Milestone 1)");
        while (true) {
            System.out.printf("%n 1) List users            2) Register user%n"
                    + " 3) Add availability      4) Create interview request%n"
                    + " 5) List requests         6) Matching strategy [%s]%n"
                    + " 7) Find & book a match   8) Session action%n"
                    + " 9) List sessions        10) Run scripted demo%n"
                    + " 0) Exit%n", mediator.getMatchingStrategy().name());
            try {
                String choice = ask("Choose");
                switch (choice) {
                    case "1" -> repo.users().forEach(u -> System.out.println("  " + u));
                    case "2" -> registerUser();
                    case "3" -> addAvailability();
                    case "4" -> createRequest();
                    case "5" -> repo.requests().forEach(r -> System.out.println("  " + r));
                    case "6" -> chooseStrategy();
                    case "7" -> findAndBook();
                    case "8" -> sessionAction();
                    case "9" -> listSessions();
                    case "10" -> new DemoScenario(System.out).run();
                    case "0" -> {
                        System.out.println("Bye!");
                        return;
                    }
                    default -> System.out.println("Unknown option");
                }
            } catch (EndOfInput e) {
                System.out.println();
                return;
            } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException | IndexOutOfBoundsException e) {
                System.out.println("  ! " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ menu actions

    private void registerUser() {
        UserType type = pick("Type", UserType.values());
        String name = ask("Name");
        String email = ask("Email");
        Level level = pick("Level", Level.values());
        Set<String> skills = csv(ask("Skills (comma separated)"));
        RegistrationForm form;
        if (type == UserType.CANDIDATE) {
            form = RegistrationForm.candidate(name, email, level, skills, ask("Target role"));
        } else {
            String company = ask("Company");
            int yoe = Integer.parseInt(ask("Years of experience"));
            Set<InterviewType> types = csv(ask("Interview types (CODING,SYSTEM_DESIGN,BEHAVIORAL; blank = all)"))
                    .stream().map(t -> InterviewType.valueOf(t.toUpperCase(Locale.ROOT)))
                    .collect(Collectors.toCollection(() -> EnumSet.noneOf(InterviewType.class)));
            form = RegistrationForm.interviewer(name, email, level, skills, company, yoe, types);
        }
        User user = mediator.register(type, form);
        System.out.println("  Registered " + user);
    }

    private void addAvailability() {
        String id = ask("Interviewer id (e.g. I-001)");
        for (String s : ask("Slots, comma separated (yyyy-MM-dd HH:mm)").split(",")) {
            if (!s.isBlank()) {
                mediator.addAvailability(id, TimeSlot.parse(s));
            }
        }
        Interviewer i = repo.interviewer(id);
        System.out.println("  " + i.getName() + " open slots: " + i.getOpenSlots());
    }

    private void createRequest() {
        InterviewRequest.Builder b = mediator.newRequest(ask("Candidate id (e.g. C-001)"))
                .type(pick("Interview type", InterviewType.values()));
        String level = ask("Target level (blank = candidate's own level)");
        if (!level.isBlank()) {
            b.targetLevel(Level.valueOf(level.trim().toUpperCase(Locale.ROOT)));
        }
        b.skills(csv(ask("Skills to practise (blank = candidate's skills)")));
        for (String s : ask("Preferred slots, comma separated (yyyy-MM-dd HH:mm)").split(",")) {
            if (!s.isBlank()) {
                b.preferredSlot(TimeSlot.parse(s));
            }
        }
        b.notes(ask("Notes (optional)"));
        System.out.println("  Created " + mediator.submitRequest(b));
    }

    private void chooseStrategy() {
        for (int i = 0; i < STRATEGIES.size(); i++) {
            System.out.printf("  %d) %-14s %s%n", i + 1, STRATEGIES.get(i).name(), STRATEGIES.get(i).description());
        }
        int n = Integer.parseInt(ask("Strategy")) - 1;
        mediator.setMatchingStrategy(STRATEGIES.get(n));
        System.out.println("  Now using " + mediator.getMatchingStrategy().name());
    }

    private void findAndBook() {
        String requestId = ask("Request id (e.g. R-001)");
        List<MatchProposal> proposals = mediator.findMatches(requestId, 5);
        if (proposals.isEmpty()) {
            System.out.println("  No eligible interviewer has a matching free slot.");
            return;
        }
        System.out.println("  #  score  interviewer          slot");
        for (int i = 0; i < proposals.size(); i++) {
            System.out.printf("  %d) %s%n", i + 1, proposals.get(i));
        }
        String pick = ask("Book which one? (number, blank = none)");
        if (!pick.isBlank()) {
            InterviewSession s = mediator.book(requestId, proposals.get(Integer.parseInt(pick) - 1));
            System.out.println("  Booked " + s + " - waiting for interviewer confirmation");
        }
    }

    private void sessionAction() {
        String id = ask("Session id (e.g. S-001)");
        InterviewSession s = repo.session(id);
        System.out.println("  " + s);
        String action = ask("Action: confirm | decline | start | complete | cancel").toLowerCase(Locale.ROOT);
        switch (action) {
            case "confirm" -> mediator.confirm(id, s.getInterviewer().getId());
            case "decline" -> mediator.decline(id, s.getInterviewer().getId(), ask("Reason"));
            case "start" -> mediator.start(id);
            case "complete" -> mediator.complete(id);
            case "cancel" -> mediator.cancel(id, ask("Cancelled by (user id)"), ask("Reason"));
            default -> throw new IllegalArgumentException("Unknown action " + action);
        }
        System.out.println("  Now " + s.getStatus());
    }

    private void listSessions() {
        if (repo.sessions().isEmpty()) {
            System.out.println("  No sessions yet.");
        }
        for (InterviewSession s : repo.sessions()) {
            System.out.println("  " + s);
            s.getHistory().forEach(t -> System.out.println("      " + t));
        }
    }

    // ------------------------------------------------------------------ input helpers

    private String ask(String prompt) {
        System.out.print(prompt + ": ");
        if (!in.hasNextLine()) {
            throw new EndOfInput();
        }
        return in.nextLine().trim();
    }

    private <E extends Enum<E>> E pick(String prompt, E[] values) {
        String options = Arrays.stream(values).map(Enum::name).collect(Collectors.joining("/"));
        String answer = ask(prompt + " (" + options + ")");
        for (E v : values) {
            if (v.name().equalsIgnoreCase(answer)) {
                return v;
            }
        }
        throw new IllegalArgumentException("Expected one of " + options);
    }

    /** Thrown when stdin is closed (e.g. piped input ran out). */
    private static final class EndOfInput extends RuntimeException {
    }

    private static Set<String> csv(String text) {
        return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
    }
}
