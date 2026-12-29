package com.example.data

object SeedCatalog {

    data class TimetableTemplate(
        val id: String,
        val scheduleType: ScheduleType,
        val title: String,
        val category: BlockCategory,
        val startMinutes: Int,
        val endMinutes: Int,
        val lightStudyMinutes: Int,
        val sortOrder: Int
    )

    val defaultWeekdayTimetable: List<TimetableTemplate> = listOf(
        TimetableTemplate("wd_01", ScheduleType.WEEKDAY, "Wake up", BlockCategory.ROUTINE, 5 * 60, 6 * 60 + 45, 0, 1),
        TimetableTemplate("wd_02", ScheduleType.WEEKDAY, "College bus", BlockCategory.ROUTINE, 6 * 60 + 45, 7 * 60 + 50, 0, 2),
        TimetableTemplate("wd_03", ScheduleType.WEEKDAY, "Regular classes", BlockCategory.CLASS, 7 * 60 + 50, 11 * 60 + 15, 0, 3),
        TimetableTemplate("wd_04", ScheduleType.WEEKDAY, "Lunch", BlockCategory.ROUTINE, 11 * 60 + 15, 12 * 60, 0, 4),
        TimetableTemplate("wd_05", ScheduleType.WEEKDAY, "SDE class & primary DSA practice", BlockCategory.DSA, 12 * 60, 15 * 60, 15, 5),
        TimetableTemplate("wd_06", ScheduleType.WEEKDAY, "Travel home", BlockCategory.ROUTINE, 15 * 60, 16 * 60 + 30, 0, 6),
        TimetableTemplate("wd_07", ScheduleType.WEEKDAY, "Rest", BlockCategory.REST, 16 * 60 + 30, 17 * 60 + 30, 0, 7),
        TimetableTemplate("wd_08", ScheduleType.WEEKDAY, "Flexible internship work", BlockCategory.INTERNSHIP, 17 * 60 + 30, 19 * 60 + 30, 0, 8),
        TimetableTemplate("wd_09", ScheduleType.WEEKDAY, "Independent DSA revision", BlockCategory.REVISION, 19 * 60 + 30, 20 * 60, 15, 9),
        TimetableTemplate("wd_10", ScheduleType.WEEKDAY, "Personal time", BlockCategory.REST, 20 * 60, 21 * 60, 0, 10),
        TimetableTemplate("wd_11", ScheduleType.WEEKDAY, "Dinner", BlockCategory.ROUTINE, 21 * 60, 21 * 60 + 30, 0, 11),
        TimetableTemplate("wd_12", ScheduleType.WEEKDAY, "Wind down", BlockCategory.REST, 21 * 60 + 30, 22 * 60 + 30, 0, 12)
    )

    val defaultWeekendTimetable: List<TimetableTemplate> = listOf(
        TimetableTemplate("we_01", ScheduleType.WEEKEND, "Wake up & slow morning", BlockCategory.ROUTINE, 7 * 60, 8 * 60 + 30, 0, 1),
        TimetableTemplate("we_02", ScheduleType.WEEKEND, "Focused DSA practice block", BlockCategory.DSA, 9 * 60, 11 * 60, 20, 2),
        TimetableTemplate("we_03", ScheduleType.WEEKEND, "Lunch & break", BlockCategory.REST, 12 * 60 + 30, 14 * 60, 0, 3),
        TimetableTemplate("we_04", ScheduleType.WEEKEND, "Weekly revision & Confusion Notebook", BlockCategory.REVISION, 16 * 60, 17 * 60, 15, 4),
        TimetableTemplate("we_05", ScheduleType.WEEKEND, "Optional internship catch-up", BlockCategory.INTERNSHIP, 17 * 60 + 30, 19 * 60, 0, 5),
        TimetableTemplate("we_06", ScheduleType.WEEKEND, "Personal time & rest", BlockCategory.REST, 19 * 60, 21 * 60, 0, 6)
    )

    data class ReminderTemplate(
        val id: String,
        val label: String,
        val message: String,
        val hour: Int,
        val minute: Int,
        val sortOrder: Int
    )

    val defaultReminders: List<ReminderTemplate> = listOf(
        ReminderTemplate(
            id = "rem_dsa_start",
            label = "Start DSA Practice",
            message = "Start your DSA practice. Try a calm 5-minute quick start first!",
            hour = 12,
            minute = 0,
            sortOrder = 1
        ),
        ReminderTemplate(
            id = "rem_internship",
            label = "Internship Work",
            message = "Internship work block. Wrap up cleanly before 7:30 PM revision.",
            hour = 17,
            minute = 30,
            sortOrder = 2
        ),
        ReminderTemplate(
            id = "rem_retry_independent",
            label = "Independent Retry",
            message = "Retry today's problem independently without checking hints or code.",
            hour = 19,
            minute = 30,
            sortOrder = 3
        ),
        ReminderTemplate(
            id = "rem_daily_log",
            label = "Daily Progress Log",
            message = "Log today's DSA progress before midnight to keep your genuine streak alive.",
            hour = 20,
            minute = 30,
            sortOrder = 4
        )
    )

    val patternComparisons: List<PatternComparison> = listOf(
        PatternComparison(
            id = "prefix_vs_window",
            leftTitle = "Prefix Sum",
            rightTitle = "Sliding Window",
            summary = "Both solve contiguous subarray problems, so it is very common to mix them up. Check whether the array has negative numbers and whether you need repeated range sums or a shrinking window.",
            leftUseWhen = "• Array can contain negative numbers or zeros\n• You need the sum of many arbitrary ranges [L, R]\n• You count subarrays whose sum equals K (with HashMap)\n• Expanding/shrinking doesn't monotonically change the condition",
            rightUseWhen = "• All elements are non-negative (or condition is monotonic)\n• Subarray/substring is contiguous and has a fixed or growing/shrinking size\n• Moving right always expands state; moving left always shrinks/fixes it\n• Finding longest/shortest valid window",
            keyDifference = "Sliding window relies on a one-way rule: adding makes the sum bigger, removing makes it smaller. Negative numbers break that rule — switch to Prefix Sum + HashMap!",
            cppTip = "Prefix Sum: sum(L..R) = pref[R+1] - pref[L].\nSliding Window: while (sum > target) sum -= nums[left++];"
        ),
        PatternComparison(
            id = "two_pointers_vs_window",
            leftTitle = "Two Pointers",
            rightTitle = "Sliding Window",
            summary = "Sliding window is actually a specialized version of two pointers where you track the aggregate state inside [left, right].",
            leftUseWhen = "• Comparing pairs or triplets in a sorted array (e.g., Two Sum II)\n• Opposite ends moving inward (left = 0, right = n-1)\n• In-place array partitioning or palindrome checks",
            rightUseWhen = "• You care about ALL elements between left and right\n• Tracking running sum, frequency map, or distinct count inside the window\n• Both pointers move forward from index 0",
            keyDifference = "Opposite two pointers inspect individual endpoints. Sliding window maintains a live summary of the entire range between the pointers.",
            cppTip = "Two Pointers: if (a[l] + a[r] < target) l++; else r--;"
        ),
        PatternComparison(
            id = "hashmap_vs_hashset",
            leftTitle = "HashMap (unordered_map)",
            rightTitle = "HashSet (unordered_set)",
            summary = "Use HashSet when presence/uniqueness is enough. Upgrade to HashMap when you need a count, index, or prefix sum frequency.",
            leftUseWhen = "• Storing value -> index (Two Sum)\n• Counting frequencies (anagrams, majority element)\n• Counting how many times a prefix sum appeared",
            rightUseWhen = "• Checking if an element was seen before (duplicates)\n• Storing unique elements only\n• Fast O(1) membership lookup without attached value",
            keyDifference = "HashSet answers \"have I seen it?\". HashMap answers \"how many times / where did I see it?\".",
            cppTip = "if (mp.find(need) != mp.end()) // HashMap lookup before inserting"
        ),
        PatternComparison(
            id = "bfs_vs_dfs",
            leftTitle = "BFS (Queue)",
            rightTitle = "DFS (Recursion / Stack)",
            summary = "Both visit every reachable node in O(V + E), just in different orders.",
            leftUseWhen = "• Shortest path in an unweighted graph or grid\n• Level-by-level tree traversal\n• Finding minimum steps/minutes to spread",
            rightUseWhen = "• Exploring all paths / backtracking\n• Detecting cycles, topological sort, connected components\n• Deep tree properties like height or subtree sum",
            keyDifference = "BFS explores ripples outward (shortest steps first). DFS commits down one branch before backtracking.",
            cppTip = "BFS uses queue<int>; DFS uses recursion or stack<int>."
        )
    )

    val roadmapTopics: List<RoadmapTopic> = listOf(
        // --- 30-Day Foundation Phase ---
        RoadmapTopic(
            id = "foundation_arrays",
            phase = "30-Day Foundation",
            dayRange = "Days 1–7",
            title = "Arrays & Basic Problem Solving",
            explanation = "Build rock-solid confidence with traversal, min/max tracking, reversing in-place, and avoiding off-by-one bugs before touching fancy data structures.",
            patternHint = "Always trace indices on an array of size 3 by hand. Ask: can I track the best answer while scanning once?",
            revisionExercise = "Without looking at old code, write a single-pass loop in C++ that finds both the largest and second-largest distinct elements in a vector.",
            problems = listOf(
                RoadmapProblem("arr_1", 1929, "Concatenation of Array", Difficulty.EASY, "https://leetcode.com/problems/concatenation-of-array/"),
                RoadmapProblem("arr_2", 1480, "Running Sum of 1d Array", Difficulty.EASY, "https://leetcode.com/problems/running-sum-of-1d-array/"),
                RoadmapProblem("arr_3", 121, "Best Time to Buy and Sell Stock", Difficulty.EASY, "https://leetcode.com/problems/best-time-to-buy-and-sell-stock/"),
                RoadmapProblem("arr_4", 283, "Move Zeroes", Difficulty.EASY, "https://leetcode.com/problems/move-zeroes/"),
                RoadmapProblem("arr_5", 53, "Maximum Subarray", Difficulty.MEDIUM, "https://leetcode.com/problems/maximum-subarray/")
            )
        ),
        RoadmapTopic(
            id = "foundation_hashing",
            phase = "30-Day Foundation",
            dayRange = "Days 8–12",
            title = "Hashing & Frequency Counting",
            explanation = "Trade a little extra memory for O(1) lookups using unordered_map and unordered_set so you stop writing nested O(n²) loops.",
            patternHint = "Whenever a brute-force solution searches the rest of the array for a match, ask: what complement do I store in a map?",
            revisionExercise = "Explain aloud in 2 sentences why Two Sum drops from O(n²) to O(n) using unordered_map.",
            problems = listOf(
                RoadmapProblem("hash_1", 217, "Contains Duplicate", Difficulty.EASY, "https://leetcode.com/problems/contains-duplicate/"),
                RoadmapProblem("hash_2", 242, "Valid Anagram", Difficulty.EASY, "https://leetcode.com/problems/valid-anagram/"),
                RoadmapProblem("hash_3", 1, "Two Sum", Difficulty.EASY, "https://leetcode.com/problems/two-sum/"),
                RoadmapProblem("hash_4", 347, "Top K Frequent Elements", Difficulty.MEDIUM, "https://leetcode.com/problems/top-k-frequent-elements/")
            )
        ),
        RoadmapTopic(
            id = "foundation_two_pointers",
            phase = "30-Day Foundation",
            dayRange = "Days 13–17",
            title = "Two Pointers",
            explanation = "Move two indices smartly from opposite ends or at different speeds (slow/fast) to eliminate redundant comparisons.",
            patternHint = "If the input is sorted or you are modifying an array in-place, test if two indices can replace a nested loop.",
            revisionExercise = "Dry run Valid Palindrome with \"A man, a plan, a canal: Panama\" tracking l and r explicitly.",
            problems = listOf(
                RoadmapProblem("tp_1", 125, "Valid Palindrome", Difficulty.EASY, "https://leetcode.com/problems/valid-palindrome/"),
                RoadmapProblem("tp_2", 26, "Remove Duplicates from Sorted Array", Difficulty.EASY, "https://leetcode.com/problems/remove-duplicates-from-sorted-array/"),
                RoadmapProblem("tp_3", 167, "Two Sum II - Input Array Is Sorted", Difficulty.MEDIUM, "https://leetcode.com/problems/two-sum-ii-input-array-is-sorted/"),
                RoadmapProblem("tp_4", 11, "Container With Most Water", Difficulty.MEDIUM, "https://leetcode.com/problems/container-with-most-water/")
            )
        ),
        RoadmapTopic(
            id = "foundation_prefix_window",
            phase = "30-Day Foundation",
            dayRange = "Days 18–22",
            title = "Prefix Sum & Sliding Window",
            explanation = "Master the exact difference between prefix sum (handles negative numbers & arbitrary ranges) and sliding window (monotonic contiguous ranges).",
            patternHint = "First check: can numbers be negative? Yes -> Prefix Sum + HashMap. No -> Sliding Window!",
            revisionExercise = "Open Confusion Notebook -> review Prefix Sum vs Sliding Window card, then classify 3 array problems without coding them.",
            problems = listOf(
                RoadmapProblem("pw_1", 303, "Range Sum Query - Immutable", Difficulty.EASY, "https://leetcode.com/problems/range-sum-query-immutable/"),
                RoadmapProblem("pw_2", 724, "Find Pivot Index", Difficulty.EASY, "https://leetcode.com/problems/find-pivot-index/"),
                RoadmapProblem("pw_3", 643, "Maximum Average Subarray I", Difficulty.EASY, "https://leetcode.com/problems/maximum-average-subarray-i/"),
                RoadmapProblem("pw_4", 209, "Minimum Size Subarray Sum", Difficulty.MEDIUM, "https://leetcode.com/problems/minimum-size-subarray-sum/"),
                RoadmapProblem("pw_5", 560, "Subarray Sum Equals K", Difficulty.MEDIUM, "https://leetcode.com/problems/subarray-sum-equals-k/")
            )
        ),
        RoadmapTopic(
            id = "foundation_sorting_bs",
            phase = "30-Day Foundation",
            dayRange = "Days 23–26",
            title = "Sorting & Binary Search",
            explanation = "Use sorting to reveal structure and binary search to cut sorted search spaces in half every iteration using mid = l + (r - l) / 2.",
            patternHint = "Keep loop invariants explicit: what does [l, r] guarantee before and after updating l or r?",
            revisionExercise = "Write binary search from memory and verify it on arrays of length 1, 2, and 3.",
            problems = listOf(
                RoadmapProblem("bs_1", 704, "Binary Search", Difficulty.EASY, "https://leetcode.com/problems/binary-search/"),
                RoadmapProblem("bs_2", 35, "Search Insert Position", Difficulty.EASY, "https://leetcode.com/problems/search-insert-position/"),
                RoadmapProblem("bs_3", 33, "Search in Rotated Sorted Array", Difficulty.MEDIUM, "https://leetcode.com/problems/search-in-rotated-sorted-array/"),
                RoadmapProblem("bs_4", 56, "Merge Intervals", Difficulty.MEDIUM, "https://leetcode.com/problems/merge-intervals/")
            )
        ),
        RoadmapTopic(
            id = "foundation_revision",
            phase = "30-Day Foundation",
            dayRange = "Days 27–30",
            title = "Revision & Mixed Problems",
            explanation = "Re-solve your hardest 3 problems from memory without peeking. Pattern recognition grows when you choose the tool yourself!",
            patternHint = "Spend the first 3 minutes naming which pattern fits before writing a single line of C++.",
            revisionExercise = "Pick 2 older problems marked 'Needs revision' and dry-run them on paper before coding.",
            problems = listOf(
                RoadmapProblem("rev_1", 3, "Longest Substring Without Repeating Characters", Difficulty.MEDIUM, "https://leetcode.com/problems/longest-substring-without-repeating-characters/"),
                RoadmapProblem("rev_2", 238, "Product of Array Except Self", Difficulty.MEDIUM, "https://leetcode.com/problems/product-of-array-except-self/"),
                RoadmapProblem("rev_3", 15, "3Sum", Difficulty.MEDIUM, "https://leetcode.com/problems/3sum/")
            )
        ),

        // --- Core Placement Tracks ---
        RoadmapTopic(
            id = "core_strings",
            phase = "Core Placement Track",
            dayRange = "Module 1",
            title = "Strings",
            explanation = "Practice frequency arrays of size 26, substring windows, and clean C++ string handling without unnecessary copies.",
            patternHint = "Use int freq[26] = {0} for lowercase English letters instead of a heavy HashMap.",
            revisionExercise = "Compare std::string::substr cost inside loops vs passing indices.",
            problems = listOf(
                RoadmapProblem("str_1", 14, "Longest Common Prefix", Difficulty.EASY, "https://leetcode.com/problems/longest-common-prefix/"),
                RoadmapProblem("str_2", 49, "Group Anagrams", Difficulty.MEDIUM, "https://leetcode.com/problems/group-anagrams/"),
                RoadmapProblem("str_3", 5, "Longest Palindromic Substring", Difficulty.MEDIUM, "https://leetcode.com/problems/longest-palindromic-substring/")
            )
        ),
        RoadmapTopic(
            id = "core_linked_lists",
            phase = "Core Placement Track",
            dayRange = "Module 2",
            title = "Linked Lists",
            explanation = "Draw boxes and arrows! Dummy head nodes and slow/fast pointers make pointer manipulation surprisingly calm.",
            patternHint = "Always save next = curr->next before changing curr->next.",
            revisionExercise = "Reverse a 3-node list on paper showing prev, curr, and next at each step.",
            problems = listOf(
                RoadmapProblem("ll_1", 206, "Reverse Linked List", Difficulty.EASY, "https://leetcode.com/problems/reverse-linked-list/"),
                RoadmapProblem("ll_2", 21, "Merge Two Sorted Lists", Difficulty.EASY, "https://leetcode.com/problems/merge-two-sorted-lists/"),
                RoadmapProblem("ll_3", 141, "Linked List Cycle", Difficulty.EASY, "https://leetcode.com/problems/linked-list-cycle/")
            )
        ),
        RoadmapTopic(
            id = "core_stacks",
            phase = "Core Placement Track",
            dayRange = "Module 3",
            title = "Stacks",
            explanation = "LIFO structures shine for matching brackets, undo states, and monotonic next-greater-element problems.",
            patternHint = "Ask: do I need to resolve the most recent unmatched item first?",
            revisionExercise = "Trace Daily Temperatures using a stack of indices.",
            problems = listOf(
                RoadmapProblem("stk_1", 20, "Valid Parentheses", Difficulty.EASY, "https://leetcode.com/problems/valid-parentheses/"),
                RoadmapProblem("stk_2", 155, "Min Stack", Difficulty.MEDIUM, "https://leetcode.com/problems/min-stack/"),
                RoadmapProblem("stk_3", 739, "Daily Temperatures", Difficulty.MEDIUM, "https://leetcode.com/problems/daily-temperatures/")
            )
        ),
        RoadmapTopic(
            id = "core_queues",
            phase = "Core Placement Track",
            dayRange = "Module 4",
            title = "Queues",
            explanation = "FIFO ordering powers sliding-window maximums (deque), level-order traversal, and fair scheduling.",
            patternHint = "If you need O(1) push/pop at both ends, reach for std::deque.",
            revisionExercise = "Implement a queue mentally using two stacks and trace push/pop.",
            problems = listOf(
                RoadmapProblem("q_1", 232, "Implement Queue using Stacks", Difficulty.EASY, "https://leetcode.com/problems/implement-queue-using-stacks/"),
                RoadmapProblem("q_2", 933, "Number of Recent Calls", Difficulty.EASY, "https://leetcode.com/problems/number-of-recent-calls/")
            )
        ),
        RoadmapTopic(
            id = "core_recursion",
            phase = "Core Placement Track",
            dayRange = "Module 5",
            title = "Recursion",
            explanation = "Focus on three things only: base case, smaller subproblem, and what the current call returns.",
            patternHint = "Never trace 10 levels deep; trust the recursive contract for n-1.",
            revisionExercise = "Draw the call stack tree for fib(4).",
            problems = listOf(
                RoadmapProblem("rec_1", 509, "Fibonacci Number", Difficulty.EASY, "https://leetcode.com/problems/fibonacci-number/"),
                RoadmapProblem("rec_2", 50, "Pow(x, n)", Difficulty.MEDIUM, "https://leetcode.com/problems/powx-n/")
            )
        ),
        RoadmapTopic(
            id = "core_backtracking",
            phase = "Core Placement Track",
            dayRange = "Module 6",
            title = "Backtracking",
            explanation = "Choose, explore, undo (pop_back). It is controlled recursion over decision trees.",
            patternHint = "Draw the pick / skip tree for an array of size 2 before coding.",
            revisionExercise = "List the exact 3 lines of every backtracking template: push, recurse, pop.",
            problems = listOf(
                RoadmapProblem("bt_1", 78, "Subsets", Difficulty.MEDIUM, "https://leetcode.com/problems/subsets/"),
                RoadmapProblem("bt_2", 39, "Combination Sum", Difficulty.MEDIUM, "https://leetcode.com/problems/combination-sum/")
            )
        ),
        RoadmapTopic(
            id = "core_trees",
            phase = "Core Placement Track",
            dayRange = "Module 7",
            title = "Trees",
            explanation = "Trees are recursive by nature: solve for left child, solve for right child, combine at root.",
            patternHint = "Choose DFS for heights/paths and BFS queue for levels.",
            revisionExercise = "Write inorder, preorder, and postorder traversal orders for a 3-node tree.",
            problems = listOf(
                RoadmapProblem("tr_1", 104, "Maximum Depth of Binary Tree", Difficulty.EASY, "https://leetcode.com/problems/maximum-depth-of-binary-tree/"),
                RoadmapProblem("tr_2", 226, "Invert Binary Tree", Difficulty.EASY, "https://leetcode.com/problems/invert-binary-tree/"),
                RoadmapProblem("tr_3", 102, "Binary Tree Level Order Traversal", Difficulty.MEDIUM, "https://leetcode.com/problems/binary-tree-level-order-traversal/")
            )
        ),
        RoadmapTopic(
            id = "core_heaps",
            phase = "Core Placement Track",
            dayRange = "Module 8",
            title = "Heaps / Priority Queue",
            explanation = "Keep track of the top K smallest or largest elements dynamically in O(log K) per update.",
            patternHint = "In C++, priority_queue<int> is a max-heap by default; use greater<int> for a min-heap.",
            revisionExercise = "Explain why finding K largest uses a min-heap of size K.",
            problems = listOf(
                RoadmapProblem("hp_1", 703, "Kth Largest Element in a Stream", Difficulty.EASY, "https://leetcode.com/problems/kth-largest-element-in-a-stream/"),
                RoadmapProblem("hp_2", 215, "Kth Largest Element in an Array", Difficulty.MEDIUM, "https://leetcode.com/problems/kth-largest-element-in-an-array/")
            )
        ),
        RoadmapTopic(
            id = "core_graphs",
            phase = "Core Placement Track",
            dayRange = "Module 9",
            title = "Graphs",
            explanation = "Represent connections as an adjacency list and track visited[] so traversals never loop forever.",
            patternHint = "Mark nodes visited when pushing to the queue in BFS to avoid duplicates.",
            revisionExercise = "Walk through Number of Islands on a 3x3 grid.",
            problems = listOf(
                RoadmapProblem("gr_1", 200, "Number of Islands", Difficulty.MEDIUM, "https://leetcode.com/problems/number-of-islands/"),
                RoadmapProblem("gr_2", 994, "Rotting Oranges", Difficulty.MEDIUM, "https://leetcode.com/problems/rotting-oranges/")
            )
        ),
        RoadmapTopic(
            id = "core_greedy",
            phase = "Core Placement Track",
            dayRange = "Module 10",
            title = "Greedy Algorithms",
            explanation = "Make the best local decision at each step when you can justify why it never blocks the global optimum.",
            patternHint = "Always try to invent a counterexample! If one exists, you probably need DP.",
            revisionExercise = "Test greedy coin change on coins [1, 3, 4] for target 6 to see why counterexamples matter.",
            problems = listOf(
                RoadmapProblem("gd_1", 455, "Assign Cookies", Difficulty.EASY, "https://leetcode.com/problems/assign-cookies/"),
                RoadmapProblem("gd_2", 55, "Jump Game", Difficulty.MEDIUM, "https://leetcode.com/problems/jump-game/")
            )
        ),
        RoadmapTopic(
            id = "core_dp",
            phase = "Core Placement Track",
            dayRange = "Module 11",
            title = "Dynamic Programming",
            explanation = "Start with plain recursion, notice repeated states, cache them in dp[], and only then convert to tabulation.",
            patternHint = "Define what dp[i] means in one plain English sentence before coding.",
            revisionExercise = "Write the state sentence for Climbing Stairs and House Robber.",
            problems = listOf(
                RoadmapProblem("dp_1", 70, "Climbing Stairs", Difficulty.EASY, "https://leetcode.com/problems/climbing-stairs/"),
                RoadmapProblem("dp_2", 198, "House Robber", Difficulty.MEDIUM, "https://leetcode.com/problems/house-robber/"),
                RoadmapProblem("dp_3", 322, "Coin Change", Difficulty.MEDIUM, "https://leetcode.com/problems/coin-change/")
            )
        )
    )

    val allTopicNames: List<String> = listOf(
        "Arrays", "Hashing", "Two Pointers", "Prefix Sum", "Sliding Window",
        "Sorting", "Binary Search", "Strings", "Linked Lists", "Stacks",
        "Queues", "Recursion", "Backtracking", "Trees", "Heaps",
        "Graphs", "Greedy", "Dynamic Programming"
    )
}
