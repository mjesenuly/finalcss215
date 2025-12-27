import java.util.*;

public class Main {

    // SRP
    private static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        // Strategy(using interface PointsRule)
        PointsRule rule = new ThreeOneZeroRule();

        //DIP
        Tournament tournament = new Tournament("SDU League 2025", rule);

        // Composite(building tournament structure)
        TournamentStage season = new TournamentStage("Season");
        TournamentStage groupA = new TournamentStage("Group A");
        season.add(groupA);
        tournament.setRootStage(season);

        boolean running = true;

        while (running) {
            System.out.println("\n=== FOOTBALL TOURNAMENT MENU ===");
            System.out.println("1. Add team");
            System.out.println("2. Create match");
            System.out.println("3. Enter match result");
            System.out.println("4. Show tournament structure");
            System.out.println("5. Show standings");
            System.out.println("0. Exit");
            System.out.print("Choose option: ");

            int choice = readInt();

            switch (choice) {
                case 1:
                    addTeam(tournament);
                    break;
                case 2:
                    createMatch(tournament, groupA);
                    break;
                case 3:
                    enterResult(tournament);
                    break;
                case 4:
                    tournament.printStructure();
                    break;
                case 5:
                    tournament.printStandings();
                    break;
                case 0:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option");
            }
        }

        System.out.println("Program finished.");
    }

    // Encapsulation: input handling hidden in methods
    private static int readInt() {
        while (!scanner.hasNextInt()) {
            scanner.nextLine();
            System.out.print("Enter a number: ");
        }
        int x = scanner.nextInt();
        scanner.nextLine();
        return x;
    }

    private static String readLineNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = scanner.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("Empty input. Try again.");
        }
    }

    /* ================= TEAMS ================= */

    private static void addTeam(Tournament tournament) {
        String name = readLineNonEmpty("Enter team name: ");
        tournament.registerTeam(name);
    }

    private static void printTeams(Tournament tournament) {
        List<Team> teams = tournament.getTeams();
        if (teams.isEmpty()) {
            System.out.println("No teams added yet.");
            return;
        }
        System.out.println("\n=== TEAMS LIST ===");
        for (int i = 0; i < teams.size(); i++) {
            System.out.println((i + 1) + ") " + teams.get(i).getName());
        }
    }

    private static Team readExistingTeam(Tournament tournament, String prompt) {
        while (true) {
            printTeams(tournament);
            String name = readLineNonEmpty(prompt);
            Team t = tournament.getTeamIfExists(name);
            if (t != null) return t;
            System.out.println("Error: team not found. Choose from the list.");
        }
    }

    /* ================= MATCH ================= */

    private static void createMatch(Tournament tournament, TournamentStage stage) {

        if (tournament.getTeams().size() < 2) {
            System.out.println("Add at least two teams first.");
            return;
        }

        String id = readLineNonEmpty("Enter match ID: ");

        //unique match ID
        if (tournament.getMatchById(id) != null) {
            System.out.println("Error: match with this ID already exists.");
            return;
        }

        Team home = readExistingTeam(tournament, "Enter HOME team: ");
        Team away = readExistingTeam(tournament, "Enter AWAY team: ");

        if (home.equals(away)) {
            System.out.println("Teams must be different.");
            return;
        }

        // Builder pattern
        Match match = new MatchBuilder()
                .setId(id)
                .setHome(home)
                .setAway(away)
                .build();

        // Composite: adding leaf to structure
        stage.add(new MatchNode(match));
        tournament.reindexMatches();

        System.out.println("Match created.");
    }

    private static void printMatches(Tournament tournament) {
        Collection<Match> matches = tournament.getAllMatches();
        if (matches.isEmpty()) {
            System.out.println("No matches created yet.");
            return;
        }

        System.out.println("\n=== MATCHES LIST ===");
        for (Match m : matches) {
            String score = (m.getResult() == null)
                    ? "vs"
                    : m.getResult().getHomeGoals() + ":" + m.getResult().getAwayGoals();

            System.out.println("ID: " + m.getId() + " | "
                    + m.getHome().getName() + " "
                    + score + " "
                    + m.getAway().getName());
        }
    }

    private static void enterResult(Tournament tournament) {

        if (tournament.getAllMatches().isEmpty()) {
            System.out.println("No matches available.");
            return;
        }

        printMatches(tournament);

        String id = readLineNonEmpty("Enter match ID: ");
        Match match = tournament.getMatchById(id);

        if (match == null) {
            System.out.println("Error: match with this ID does not exist.");
            return;
        }

        System.out.println("Selected match: "
                + match.getHome().getName() + " vs " + match.getAway().getName());

        System.out.print("Home goals: ");
        int homeGoals = readInt();
        System.out.print("Away goals: ");
        int awayGoals = readInt();

        tournament.recordResult(id, homeGoals, awayGoals);
    }


    static class Tournament {

        // Encapsulation: internal state hidden
        private String name;
        private PointsRule rule; // Strategy
        private TournamentStage rootStage; // Composite root

        private Map<String, Match> matches = new HashMap<>();
        private Map<String, Team> teamsByName = new HashMap<>();
        private List<Team> teams = new ArrayList<>();

        public Tournament(String name, PointsRule rule) {
            this.name = name;
            this.rule = rule;
        }

        private String key(String name) {
            return name.toLowerCase();
        }

        public void registerTeam(String name) {
            String k = key(name);
            if (teamsByName.containsKey(k)) {
                System.out.println("Team already exists.");
                return;
            }
            Team t = new Team(name);
            teamsByName.put(k, t);
            teams.add(t);
            System.out.println("Team added.");
        }

        public Team getTeamIfExists(String name) {
            return teamsByName.get(key(name));
        }

        public List<Team> getTeams() {
            return teams;
        }

        public void setRootStage(TournamentStage stage) {
            rootStage = stage;
            reindexMatches();
        }

        // Composite(collecting matches from tree)
        public void reindexMatches() {
            matches.clear();
            if (rootStage != null) {
                rootStage.collectMatches(matches);
            }
        }

        public Collection<Match> getAllMatches() {
            return matches.values();
        }

        public Match getMatchById(String id) {
            return matches.get(id);
        }

        public void recordResult(String id, int h, int a) {
            Match m = matches.get(id);
            if (m == null) {
                System.out.println("Match not found.");
                return;
            }
            m.setResult(new MatchResult(h, a));
            System.out.println("Result saved.");
        }

        public void printStructure() {
            System.out.println("\nTournament: " + name);
            rootStage.print("  ");
        }

        public void printStandings() {
            Map<Team, Standing> table = new HashMap<>();
            for (Team t : teams) table.put(t, new Standing(t));

            for (Match m : matches.values()) {
                if (m.getResult() == null) continue;

                MatchResult r = m.getResult();
                Outcome ho = Outcome.fromScore(r.getHomeGoals(), r.getAwayGoals());
                Outcome ao = Outcome.fromScore(r.getAwayGoals(), r.getHomeGoals());

                // Strategy
                table.get(m.getHome()).update(r.getHomeGoals(), r.getAwayGoals(), rule.calculatePoints(ho));
                table.get(m.getAway()).update(r.getAwayGoals(), r.getHomeGoals(), rule.calculatePoints(ao));
            }

            List<Standing> list = new ArrayList<>(table.values());
            Collections.sort(list);

            System.out.println("\n=== STANDINGS ===");
            for (Standing s : list) System.out.println(s);
        }
    }

    //Composite

    interface TournamentComponent {
        // Abstraction + Composite
        void print(String indent);
        void collectMatches(Map<String, Match> map);
    }

    static class TournamentStage implements TournamentComponent {
        // Composite (Composite node)
        private String name;
        private List<TournamentComponent> children = new ArrayList<>();

        public TournamentStage(String name) {
            this.name = name;
        }

        public void add(TournamentComponent c) {
            children.add(c);
        }

        public void print(String indent) {
            System.out.println(indent + "- " + name);
            for (TournamentComponent c : children) c.print(indent + "  ");
        }

        public void collectMatches(Map<String, Match> map) {
            for (TournamentComponent c : children) c.collectMatches(map);
        }
    }

    static class MatchNode implements TournamentComponent {
        // Composite (Leaf)
        private Match match;

        public MatchNode(Match match) {
            this.match = match;
        }

        public void print(String indent) {
            String score = match.getResult() == null
                    ? "vs"
                    : match.getResult().getHomeGoals() + ":" + match.getResult().getAwayGoals();

            System.out.println(indent + "* " + match.getId() + " "
                    + match.getHome().getName() + " "
                    + score + " "
                    + match.getAway().getName());
        }

        public void collectMatches(Map<String, Match> map) {
            map.put(match.getId(), match);
        }
    }

    //Builder

    static class MatchBuilder {
        // Builder pattern
        private String id;
        private Team home;
        private Team away;

        public MatchBuilder setId(String id) {
            this.id = id;
            return this;
        }

        public MatchBuilder setHome(Team home) {
            this.home = home;
            return this;
        }

        public MatchBuilder setAway(Team away) {
            this.away = away;
            return this;
        }

        public Match build() {
            if (id == null || id.isEmpty()) throw new RuntimeException("Empty ID");
            if (home == null || away == null) throw new RuntimeException("Teams not set");
            return new Match(id, home, away);
        }
    }


    static class Match {
        // Encapsulation + SRP
        private String id;
        private Team home;
        private Team away;
        private MatchResult result;

        public Match(String id, Team h, Team a) {
            this.id = id;
            home = h;
            away = a;
        }

        public String getId() { return id; }
        public Team getHome() { return home; }
        public Team getAway() { return away; }
        public MatchResult getResult() { return result; }
        public void setResult(MatchResult r) { result = r; }
    }

    static class MatchResult {
        // SRP: stores only result data
        private int homeGoals, awayGoals;

        public MatchResult(int h, int a) {
            homeGoals = h;
            awayGoals = a;
        }

        public int getHomeGoals() { return homeGoals; }
        public int getAwayGoals() { return awayGoals; }
    }

    static class Team {
        // Encapsulation + SRP
        private String name;

        public Team(String name) {
            this.name = name;
        }

        public String getName() { return name; }

        public boolean equals(Object o) {
            if (!(o instanceof Team)) return false;
            return name.equalsIgnoreCase(((Team) o).name);
        }

        public int hashCode() {
            return name.toLowerCase().hashCode();
        }
    }


    enum Outcome {
        WIN, DRAW, LOSS;

        // Encapsulation of result logic
        public static Outcome fromScore(int a, int b) {
            if (a > b) return WIN;
            if (a == b) return DRAW;
            return LOSS;
        }
    }

    interface PointsRule {
        // Strategy interface
        int calculatePoints(Outcome o);
    }

    static class ThreeOneZeroRule implements PointsRule {
        // Strategy (Concrete)
        public int calculatePoints(Outcome o) {
            if (o == Outcome.WIN) return 3;
            if (o == Outcome.DRAW) return 1;
            return 0;
        }
    }


    static class Standing implements Comparable<Standing> {
        // SRP + Polymorphism (Comparable)
        private Team team;
        private int points, gf, ga;

        public Standing(Team t) {
            team = t;
        }

        public void update(int gFor, int gAgainst, int pts) {
            gf += gFor;
            ga += gAgainst;
            points += pts;
        }

        public int compareTo(Standing o) {
            if (o.points != points) return o.points - points;
            return (o.gf - o.ga) - (gf - ga);
        }

        public String toString() {
            return team.getName()
                    + " | Points: " + points
                    + " | Goal Diff: " + (gf - ga);
        }
    }
}
