package com.smartwaste.config;

import com.smartwaste.ai.RuleBasedAnalyzer;
import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.model.Admin;
import com.smartwaste.model.Status;
import com.smartwaste.model.WasteCategory;
import com.smartwaste.repository.AdminRepository;
import com.smartwaste.repository.AnalysisRepository;
import com.smartwaste.repository.ComplaintRepository;
import com.smartwaste.repository.HistoryRepository;
import com.smartwaste.repository.NotificationRepository;
import com.smartwaste.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * OPTIONAL demo data for presentations. Only runs when DEMO_DATA=true.
 * Every demo complaint title starts with "[DEMO]" so it can never be mistaken for real data.
 * Demo citizen login: demo.citizen@smartwaste.local / Demo@1234
 */
@Component
@Order(2)
public class DemoDataLoader implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);
    static final String DEMO_EMAIL = "demo.citizen@smartwaste.local";

    private record Template(WasteCategory category, String title, String description, String area, String location) {
    }

    private static final List<Template> TEMPLATES = List.of(
            new Template(WasteCategory.PLASTIC, "Plastic bottles piled near school gate",
                    "There is a large amount of plastic waste dumped near the school gate. Children walk through it every morning.",
                    "Anna Nagar", "2nd Avenue, opposite the school gate"),
            new Template(WasteCategory.OVERFLOWING_BIN, "Overflowing dustbin at market entrance",
                    "The dustbin near the market entrance has been overflowing for three days with a foul smell spreading to nearby shops.",
                    "Velachery", "Market entrance, Main Road"),
            new Template(WasteCategory.MEDICAL, "Used syringes near the park",
                    "Used syringes and bandages were found beside the children's playground in the park.",
                    "Adyar", "Besant Nagar park, near the playground"),
            new Template(WasteCategory.ILLEGAL_DUMPING, "Garbage dumped on vacant plot",
                    "Neighbours keep dumping garbage on the vacant plot at the end of our street. It has been growing for weeks.",
                    "Tambaram", "Vacant plot, Gandhi Street"),
            new Template(WasteCategory.CONSTRUCTION, "Construction debris blocking the road",
                    "Bricks, sand and debris from a building site are blocking half of the road.",
                    "Guindy", "Industrial Estate Road"),
            new Template(WasteCategory.E_WASTE, "Old computers left on footpath",
                    "Old computer monitors and batteries have been left on the footpath behind the shop.",
                    "T. Nagar", "Behind the electronics market"),
            new Template(WasteCategory.FOOD, "Rotten vegetables near the bus stop",
                    "Rotten vegetables and leftover food are lying near the bus stop and attracting stray animals.",
                    "Porur", "Bus stop, Mount Poonamallee Road"),
            new Template(WasteCategory.STREET, "Litter along the main street",
                    "Paper cups and wrappers are scattered along the street after the weekend market.",
                    "Mylapore", "Car Street"),
            new Template(WasteCategory.HOUSEHOLD, "Household garbage not collected",
                    "Household garbage has not been collected from our lane for five days.",
                    "Anna Nagar", "12th Main Road, lane 4"),
            new Template(WasteCategory.OVERFLOWING_BIN, "Bin overflowing near apartment complex",
                    "The community bin outside the apartment complex overflows every evening.",
                    "Velachery", "Phoenix Road, apartment gate"));

    private final boolean enabled;
    private final UserRepository users;
    private final AdminRepository admins;
    private final ComplaintRepository complaints;
    private final AnalysisRepository analyses;
    private final HistoryRepository history;
    private final NotificationRepository notifications;
    private final PasswordEncoder encoder;
    private final RuleBasedAnalyzer analyzer = new RuleBasedAnalyzer();

    public DemoDataLoader(@Value("${app.demo-data:false}") boolean enabled, UserRepository users,
                          AdminRepository admins, ComplaintRepository complaints, AnalysisRepository analyses,
                          HistoryRepository history, NotificationRepository notifications, PasswordEncoder encoder) {
        this.enabled = enabled;
        this.users = users;
        this.admins = admins;
        this.complaints = complaints;
        this.analyses = analyses;
        this.history = history;
        this.notifications = notifications;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        if (users.emailExists(DEMO_EMAIL)) {
            log.info("Demo data already loaded.");
            return;
        }
        List<com.smartwaste.dto.OfficerView> staff = admins.listAll();
        if (staff.isEmpty()) return;
        Admin officer = admins.findById(staff.get(0).id()).orElseThrow();

        LocalDateTime now = LocalDateTime.now();
        long userId = users.insert("Demo Citizen", DEMO_EMAIL, "9876543210", encoder.encode("Demo@1234"),
                "12 Demo Street, Chennai", "Anna Nagar", now);
        Random random = new Random(42);
        int count = 36;

        for (int i = 0; i < count; i++) {
            Template t = TEMPLATES.get(i % TEMPLATES.size());
            int daysAgo = random.nextInt(58);
            LocalDateTime created = now.minusDays(daysAgo).minusHours(random.nextInt(10)).minusMinutes(random.nextInt(60));
            AiAnalysis a = analyzer.analyze(t.title(), t.category(), t.description(), t.location());

            long id = complaints.insert(userId, "[DEMO] " + t.title(), t.description(), t.category().name(),
                    t.location(), t.area(), created.toLocalDate(), null, null, a.aiPriority(), created);
            String code = String.format("SWM-%d-%05d", created.getYear(), id);
            complaints.setCode(id, code);
            analyses.replace(id, a, created);
            history.add(id, null, "SUBMITTED", "Demo Citizen", "Demo complaint submitted", created);

            // Older complaints are more likely to be finished.
            List<Status> path = pathFor(daysAgo, random);
            LocalDateTime at = created;
            Status previous = Status.SUBMITTED;
            for (Status next : path) {
                at = at.plusHours(2 + random.nextInt(20));
                if (at.isAfter(now)) at = now;
                if (next == Status.ASSIGNED) {
                    complaints.assign(id, officer.id(), at);
                }
                complaints.updateStatus(id, next.name(), next == Status.RESOLVED ? at : null, at);
                history.add(id, previous.name(), next.name(), officer.name() + " (staff)", "Demo status update", at);
                previous = next;
            }
            notifications.add(userId, id, "Your complaint " + code + " has been received.", created);
        }
        log.info("Demo data loaded: {} complaints labelled [DEMO]. Demo login: {} / Demo@1234", count, DEMO_EMAIL);
    }

    private static List<Status> pathFor(int daysAgo, Random random) {
        int roll = random.nextInt(100);
        if (daysAgo > 30 && roll < 70) {
            return List.of(Status.UNDER_REVIEW, Status.ASSIGNED, Status.IN_PROGRESS, Status.RESOLVED);
        }
        if (roll < 10) return List.of();
        if (roll < 30) return List.of(Status.UNDER_REVIEW);
        if (roll < 50) return List.of(Status.UNDER_REVIEW, Status.ASSIGNED);
        if (roll < 70) return List.of(Status.UNDER_REVIEW, Status.ASSIGNED, Status.IN_PROGRESS);
        if (roll < 95) return List.of(Status.UNDER_REVIEW, Status.ASSIGNED, Status.IN_PROGRESS, Status.RESOLVED);
        return List.of(Status.UNDER_REVIEW, Status.REJECTED);
    }
}
