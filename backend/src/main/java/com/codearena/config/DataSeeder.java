package com.codearena.config;

import com.codearena.model.entity.*;
import com.codearena.model.enums.Difficulty;
import com.codearena.model.enums.Language;
import com.codearena.model.enums.Role;
import com.codearena.repository.ContestRepository;
import com.codearena.repository.ProblemRepository;
import com.codearena.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProblemRepository problemRepository;
    private final ContestRepository contestRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            ProblemRepository problemRepository,
            ContestRepository contestRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.problemRepository = problemRepository;
        this.contestRepository = contestRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User admin = userRepository.findByUsername("admin").orElseGet(() -> {
            User u = new User();
            u.setUsername("admin");
            u.setEmail("admin@codearena.dev");
            u.setFullName("CodeArena Admin");
            u.setPasswordHash(passwordEncoder.encode("admin123"));
            u.setRole(Role.ADMIN);
            return userRepository.save(u);
        });

        userRepository.findByUsername("coder").orElseGet(() -> {
            User u = new User();
            u.setUsername("coder");
            u.setEmail("coder@codearena.dev");
            u.setFullName("Alex Rivera");
            u.setPasswordHash(passwordEncoder.encode("coder123"));
            u.setRole(Role.PARTICIPANT);
            return userRepository.save(u);
        });

        if (problemRepository.count() == 0) {
            Problem p1 = seedTwoSum();
            Problem p2 = seedValidParentheses();
            Problem p3 = seedBinarySearch();
            Problem p4 = seedMaxSubarray();
            Problem p5 = seedCoinChange();

            if (contestRepository.count() == 0) {
                Contest live = new Contest();
                live.setTitle("CodeArena Weekly Sprint #1");
                live.setDescription("Open-track algorithmic sprint supporting Java, Python, Node.js, C++, C#, and PHP.");
                live.setStartTime(Instant.now().minus(2, ChronoUnit.HOURS));
                live.setEndTime(Instant.now().plus(48, ChronoUnit.HOURS));
                live.setCreatedBy(admin);
                addContestProblem(live, p1, 100, 1);
                addContestProblem(live, p2, 150, 2);
                addContestProblem(live, p4, 250, 3);
                contestRepository.save(live);

                Contest upcoming = new Contest();
                upcoming.setTitle("Industry Algorithms Challenge");
                upcoming.setDescription("Timed 2-hour coding assessment featuring arrays, binary search, and dynamic programming.");
                upcoming.setStartTime(Instant.now().plus(3, ChronoUnit.DAYS));
                upcoming.setEndTime(Instant.now().plus(3, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS));
                upcoming.setCreatedBy(admin);
                addContestProblem(upcoming, p3, 100, 1);
                addContestProblem(upcoming, p4, 200, 2);
                addContestProblem(upcoming, p5, 300, 3);
                contestRepository.save(upcoming);
            }
        }
    }

    private void addContestProblem(Contest c, Problem p, int points, int order) {
        ContestProblem cp = new ContestProblem();
        cp.setContest(c);
        cp.setProblem(p);
        cp.setPoints(points);
        cp.setOrderIndex(order);
        c.getContestProblems().add(cp);
    }

    private Problem buildProblem(
            String title, String slug, Difficulty diff, String desc, String constraints,
            String inputFmt, String outputFmt, String tags,
            Map<Language, String> templates, List<String[]> cases) {
        Problem p = new Problem();
        p.setTitle(title);
        p.setSlug(slug);
        p.setDifficulty(diff);
        p.setDescription(desc);
        p.setConstraints(constraints);
        p.setInputFormat(inputFmt);
        p.setOutputFormat(outputFmt);
        p.setTags(tags);
        p.setTimeLimitMs(2000);
        p.setMemoryLimitMb(256);

        templates.forEach((lang, code) -> {
            ProblemTemplate tpl = new ProblemTemplate();
            tpl.setProblem(p);
            tpl.setLanguage(lang);
            tpl.setStarterCode(code);
            p.getTemplates().add(tpl);
        });

        for (int i = 0; i < cases.size(); i++) {
            String[] c = cases.get(i);
            TestCase tc = new TestCase();
            tc.setProblem(p);
            tc.setInputData(c[0]);
            tc.setExpectedOutput(c[1]);
            tc.setSample(Boolean.parseBoolean(c[2]));
            tc.setOrderIndex(i + 1);
            p.getTestCases().add(tc);
        }
        return problemRepository.save(p);
    }

    private Map<Language, String> arrayTargetBoilerplate(String javaReturnHint, String pyHint, String jsHint, String cppHint, String csHint, String phpHint) {
        return Map.of(
                Language.JAVA, """
                        import java.util.*;

                        public class Main {
                            public static void main(String[] args) {
                                Scanner sc = new Scanner(System.in);
                                int n = sc.nextInt();
                                int target = sc.nextInt();
                                int[] nums = new int[n];
                                for (int i = 0; i < n; i++) nums[i] = sc.nextInt();

                                // %s
                            }
                        }
                        """.formatted(javaReturnHint),
                Language.PYTHON, """
                        import sys

                        def solve(nums, target):
                            # %s
                            pass

                        if __name__ == "__main__":
                            data = list(map(int, sys.stdin.read().split()))
                            if data:
                                n, target = data[0], data[1]
                                nums = data[2:2+n]
                                solve(nums, target)
                        """.formatted(pyHint),
                Language.NODEJS, """
                        const fs = require('fs');

                        function solve(nums, target) {
                            // %s
                        }

                        const data = fs.readFileSync(0, 'utf8').trim().split(/\\s+/).map(Number);
                        const n = data[0], target = data[1];
                        const nums = data.slice(2, 2 + n);
                        solve(nums, target);
                        """.formatted(jsHint),
                Language.CPP, """
                        #include <iostream>
                        #include <vector>
                        using namespace std;

                        int main() {
                            int n, target;
                            cin >> n >> target;
                            vector<int> nums(n);
                            for (int i = 0; i < n; i++) cin >> nums[i];

                            // %s
                            return 0;
                        }
                        """.formatted(cppHint),
                Language.CSHARP, """
                        using System;

                        public class Program {
                            public static void Main() {
                                var tokens = Console.In.ReadToEnd().Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries);
                                int n = int.Parse(tokens[0]);
                                int target = int.Parse(tokens[1]);
                                int[] nums = new int[n];
                                for (int i = 0; i < n; i++) nums[i] = int.Parse(tokens[2 + i]);

                                // %s
                            }
                        }
                        """.formatted(csHint),
                Language.PHP, """
                        <?php
                        $tokens = preg_split('/\\s+/', trim(stream_get_contents(STDIN)));
                        $n = intval($tokens[0]);
                        $target = intval($tokens[1]);
                        $nums = array_map('intval', array_slice($tokens, 2, $n));

                        // %s
                        """.formatted(phpHint)
        );
    }

    private Problem seedTwoSum() {
        String hint = "Implement your solution and print the two 0-based indices separated by a space";
        return buildProblem(
                "Two Sum",
                "two-sum",
                Difficulty.EASY,
                "Given an array of integers `nums` of length `n` and an integer `target`, print the 0-based indices `i j` (separated by a space) of the two numbers such that they add up to `target`.\n\nYou may assume that each input has exactly one valid solution, and you may not use the same element twice.",
                "2 <= n <= 10^4\n-10^9 <= nums[i], target <= 10^9",
                "Line 1: Two integers `n` and `target`\nLine 2: `n` space-separated integers",
                "Two space-separated 0-based indices `i j` (with `i < j`).",
                "Arrays, Hash Table",
                arrayTargetBoilerplate(hint, hint, hint, hint, hint, hint),
                List.of(
                        new String[]{"4 9\n2 7 11 15", "0 1", "true"},
                        new String[]{"3 6\n3 2 4", "1 2", "true"},
                        new String[]{"2 6\n3 3", "0 1", "false"},
                        new String[]{"5 -1\n-3 4 3 90 2", "0 4", "false"}
                )
        );
    }

    private Problem seedValidParentheses() {
        return buildProblem(
                "Valid Parentheses",
                "valid-parentheses",
                Difficulty.EASY,
                "Given a string `s` containing just the characters `'('`, `')'`, `'{'`, `'}'`, `'['` and `']'`, determine if the input string is valid.\n\nAn input string is valid if:\n1. Open brackets are closed by the same type of brackets.\n2. Open brackets are closed in the correct order.",
                "1 <= s.length <= 10^4",
                "A single line containing string `s`.",
                "Print `true` if valid, otherwise `false`.",
                "Stack, String",
                Map.of(
                        Language.JAVA, """
                                import java.util.*;

                                public class Main {
                                    public static boolean isValid(String s) {
                                        // Implement stack-based bracket validation
                                        return false;
                                    }

                                    public static void main(String[] args) {
                                        Scanner sc = new Scanner(System.in);
                                        String s = sc.hasNext() ? sc.next() : "";
                                        System.out.println(isValid(s) ? "true" : "false");
                                    }
                                }
                                """,
                        Language.PYTHON, """
                                import sys

                                def is_valid(s: str) -> bool:
                                    # Implement stack-based bracket validation
                                    return False

                                if __name__ == "__main__":
                                    s = sys.stdin.read().strip()
                                    print("true" if is_valid(s) else "false")
                                """,
                        Language.NODEJS, """
                                const fs = require('fs');

                                function isValid(s) {
                                    // Implement stack-based bracket validation
                                    return false;
                                }

                                const s = fs.readFileSync(0, 'utf8').trim();
                                console.log(isValid(s) ? 'true' : 'false');
                                """,
                        Language.CPP, """
                                #include <iostream>
                                #include <string>
                                using namespace std;

                                bool isValid(const string& s) {
                                    // Implement stack-based bracket validation
                                    return false;
                                }

                                int main() {
                                    string s;
                                    cin >> s;
                                    cout << (isValid(s) ? "true" : "false") << "\\n";
                                    return 0;
                                }
                                """,
                        Language.CSHARP, """
                                using System;

                                public class Program {
                                    public static bool IsValid(string s) {
                                        // Implement stack-based bracket validation
                                        return false;
                                    }

                                    public static void Main() {
                                        string s = (Console.ReadLine() ?? "").Trim();
                                        Console.WriteLine(IsValid(s) ? "true" : "false");
                                    }
                                }
                                """,
                        Language.PHP, """
                                <?php
                                function isValid(string $s): bool {
                                    // Implement stack-based bracket validation
                                    return false;
                                }

                                $s = trim(stream_get_contents(STDIN));
                                echo isValid($s) ? "true\\n" : "false\\n";
                                """
                ),
                List.of(
                        new String[]{"()[]{}", "true", "true"},
                        new String[]{"(]", "false", "true"},
                        new String[]{"({[]})", "true", "false"},
                        new String[]{"(((", "false", "false"}
                )
        );
    }

    private Problem seedBinarySearch() {
        String hint = "Implement O(log n) binary search and print the 0-based index or -1";
        return buildProblem(
                "Binary Search",
                "binary-search",
                Difficulty.EASY,
                "Given a sorted array of `n` distinct integers in ascending order and an integer `target`, write an O(log n) algorithm to find `target`.\n\nIf `target` exists, print its 0-based index. Otherwise, print `-1`.",
                "1 <= n <= 10^5\n-10^9 <= nums[i], target <= 10^9",
                "Line 1: Two integers `n` and `target`\nLine 2: `n` sorted integers",
                "Single integer: 0-based index or `-1`.",
                "Binary Search, Arrays",
                arrayTargetBoilerplate(hint, hint, hint, hint, hint, hint),
                List.of(
                        new String[]{"6 9\n-1 0 3 5 9 12", "4", "true"},
                        new String[]{"6 2\n-1 0 3 5 9 12", "-1", "true"},
                        new String[]{"1 5\n5", "0", "false"}
                )
        );
    }

    private Problem seedMaxSubarray() {
        return buildProblem(
                "Maximum Subarray",
                "maximum-subarray",
                Difficulty.MEDIUM,
                "Given an integer array `nums` of length `n`, find the contiguous subarray (containing at least one number) which has the largest sum and print its sum.",
                "1 <= n <= 10^5\n-10^4 <= nums[i] <= 10^4",
                "Line 1: Integer `n`\nLine 2: `n` space-separated integers",
                "Single integer representing the maximum subarray sum.",
                "Dynamic Programming, Kadane",
                Map.of(
                        Language.JAVA, """
                                import java.util.*;

                                public class Main {
                                    public static long maxSubArray(int[] nums) {
                                        // Implement Kadane's algorithm
                                        return 0;
                                    }

                                    public static void main(String[] args) {
                                        Scanner sc = new Scanner(System.in);
                                        int n = sc.nextInt();
                                        int[] nums = new int[n];
                                        for (int i = 0; i < n; i++) nums[i] = sc.nextInt();
                                        System.out.println(maxSubArray(nums));
                                    }
                                }
                                """,
                        Language.PYTHON, """
                                import sys

                                def max_subarray(nums):
                                    # Implement Kadane's algorithm
                                    return 0

                                if __name__ == "__main__":
                                    data = list(map(int, sys.stdin.read().split()))
                                    nums = data[1:1+data[0]]
                                    print(max_subarray(nums))
                                """,
                        Language.NODEJS, """
                                const fs = require('fs');

                                function maxSubArray(nums) {
                                    // Implement Kadane's algorithm
                                    return 0;
                                }

                                const data = fs.readFileSync(0, 'utf8').trim().split(/\\s+/).map(Number);
                                console.log(maxSubArray(data.slice(1, 1 + data[0])));
                                """,
                        Language.CPP, """
                                #include <iostream>
                                #include <vector>
                                using namespace std;

                                long long maxSubArray(const vector<int>& nums) {
                                    // Implement Kadane's algorithm
                                    return 0;
                                }

                                int main() {
                                    int n;
                                    cin >> n;
                                    vector<int> nums(n);
                                    for (int i = 0; i < n; i++) cin >> nums[i];
                                    cout << maxSubArray(nums) << "\\n";
                                    return 0;
                                }
                                """,
                        Language.CSHARP, """
                                using System;

                                public class Program {
                                    public static long MaxSubArray(int[] nums) {
                                        // Implement Kadane's algorithm
                                        return 0;
                                    }

                                    public static void Main() {
                                        var t = Console.In.ReadToEnd().Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries);
                                        int n = int.Parse(t[0]);
                                        int[] nums = new int[n];
                                        for (int i = 0; i < n; i++) nums[i] = int.Parse(t[1 + i]);
                                        Console.WriteLine(MaxSubArray(nums));
                                    }
                                }
                                """,
                        Language.PHP, """
                                <?php
                                function maxSubArray(array $nums): int {
                                    // Implement Kadane's algorithm
                                    return 0;
                                }

                                $t = preg_split('/\\s+/', trim(stream_get_contents(STDIN)));
                                $n = intval($t[0]);
                                $nums = array_map('intval', array_slice($t, 1, $n));
                                echo maxSubArray($nums) . "\\n";
                                """
                ),
                List.of(
                        new String[]{"9\n-2 1 -3 4 -1 2 1 -5 4", "6", "true"},
                        new String[]{"1\n1", "1", "true"},
                        new String[]{"5\n-5 -2 -8 -1 -4", "-1", "false"}
                )
        );
    }

    private Problem seedCoinChange() {
        String hint = "Compute minimum coins needed for amount using Dynamic Programming, or print -1";
        return buildProblem(
                "Coin Change",
                "coin-change",
                Difficulty.HARD,
                "You are given `n` coin denominations and an integer `amount`. Print the fewest number of coins needed to make up that `amount`. If that amount cannot be made up by any combination of the coins, print `-1`.\n\nYou may assume you have an infinite number of each kind of coin.",
                "1 <= n <= 12\n0 <= amount <= 10^4\n1 <= coins[i] <= 10^4",
                "Line 1: Two integers `n` and `amount`\nLine 2: `n` space-separated coin values",
                "Single integer: minimum coins or `-1`.",
                "Dynamic Programming",
                arrayTargetBoilerplate(hint, hint, hint, hint, hint, hint),
                List.of(
                        new String[]{"3 11\n1 2 5", "3", "true"},
                        new String[]{"1 3\n2", "-1", "true"},
                        new String[]{"1 0\n1", "0", "false"}
                )
        );
    }
}
