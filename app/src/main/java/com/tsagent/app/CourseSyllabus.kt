package com.tsagent.app

/**
 * The full course: 8 phases, each with its weeks and its topics, in the order to study.
 * The course page shows it step by step with tick boxes, and the assistant uses the same list to teach.
 */
object CourseSyllabus {
    data class Phase(val id: String, val title: String, val weeks: Int, val topics: List<String>)

    val phases = listOf(
        Phase("p1", "Phase 1 — Computer & Internet Basics", 2, listOf("Computer Fundamentals", "Internet, Browser, Server", "Domain, Hosting, DNS", "VS Code ব্যবহার", "File ও Folder Management")),
        Phase("p2", "Phase 2 — HTML", 3, listOf("HTML Structure", "Heading, Paragraph, Image", "Link, Table, List", "Form, Input, Button", "Semantic HTML")),
        Phase("p3", "Phase 3 — CSS", 4, listOf("CSS Fundamentals", "Color, Font, Background", "Flexbox, Grid", "Responsive Design", "Mobile-first Design", "Animation")),
        Phase("p4", "Phase 4 — JavaScript", 6, listOf("Variables, Data Types", "Functions, Loops", "Array, Objects", "DOM Manipulation", "Events", "API, JSON, Fetch", "Async/Await")),
        Phase("p5", "Phase 5 — PHP & MySQL", 6, listOf("PHP Fundamentals", "Database Design", "MySQL Queries", "Login & Registration", "CRUD System", "Admin Dashboard", "Secure Authentication")),
        Phase("p6", "Phase 6 — Advanced Website Development", 6, listOf("Laravel Framework", "REST API", "Payment Gateway Integration", "User Dashboard", "Order Management", "Email Notification", "Hosting & Deployment")),
        Phase("p7", "Phase 7 — Android App Development", 8, listOf("Dart Programming", "Flutter Fundamentals", "UI Design", "Navigation", "API Integration", "Firebase Basics", "Local Database", "App Testing", "Android APK Build")),
        Phase("p8", "Phase 8 — Professional Projects", 4, listOf("Complete Website", "Android Application", "Backend API", "Security Testing", "Performance Optimization", "Final Portfolio"))
    )

    /** A second track: Cyber Security, defensive and legal. Practice only on your own systems or authorised labs. */
    val cyberPhases = listOf(
        Phase("c1", "Cyber 1 — Computer Fundamentals & Networking", 3, listOf("Computer & OS basics", "Networking basics (IP, DNS, HTTP)", "Cisco networking concepts")),
        Phase("c2", "Cyber 2 — Linux & Python", 4, listOf("Linux command line (The Linux Command Line book)", "Linux Journey (linuxjourney.com)", "Python programming basics", "Python scripts for automation")),
        Phase("c3", "Cyber 3 — Security Fundamentals", 3, listOf("CIA triad, risk, policies (NIST SP 800-12)", "Cryptography fundamentals", "Computer security foundations")),
        Phase("c4", "Cyber 4 — Web Application Security", 4, listOf("OWASP Top 10 (owasp.org)", "Secure coding in PHP and JavaScript", "Authentication and session security")),
        Phase("c5", "Cyber 5 — Defence, Forensics & Cloud", 5, listOf("Digital forensics basics (CISA resources)", "Cloud and server security", "Security auditing and defensive labs", "Incident response basics"))
    )

    /** More skills in the academy, grouped. Learning in each group is taught in the same step-by-step way. */
    val otherSkills: List<Pair<String, List<String>>> = listOf(
        "Website" to listOf("HTML", "CSS", "JavaScript", "Bootstrap", "Tailwind CSS", "PHP", "Laravel", "MySQL", "React.js", "Node.js", "WordPress", "API Development", "Frontend", "Backend", "Full Stack"),
        "Programming languages" to listOf("Python", "PHP", "JavaScript", "Java", "C", "C++", "C#", "Kotlin", "Swift", "Go", "Rust", "TypeScript", "Dart (Flutter)", "SQL", "Ruby"),
        "Cyber Security (আইনসম্মত ল্যাবে)" to listOf("Cyber Security Fundamentals", "Ethical Hacking (authorised labs only)", "Network Security", "Web Security", "Linux Fundamentals", "Kali Linux basics (lab use only)", "OWASP Top 10", "Bug Bounty fundamentals (programme rules only)", "Digital Forensics", "Cryptography", "Malware Awareness", "Security Testing", "Privacy & Data Protection"),
        "Other skills" to listOf("AI & Machine Learning", "Graphic Design (Photoshop, Illustrator)", "Video Editing (Premiere Pro, CapCut)", "App Development (Android, Flutter, React Native)")
    )

    /** Official, free learning sources (no tracking links). */
    val sources = listOf(
        "HTML, CSS, JavaScript: MDN Web Docs (developer.mozilla.org/en-US/docs/Learn_web_development)",
        "JavaScript বই: Eloquent JavaScript (eloquentjavascript.net)",
        "PHP: PHP Manual (php.net/manual)",
        "MySQL: MySQL Documentation (dev.mysql.com/doc)",
        "Laravel: Laravel Guide (laravel.com/docs)",
        "Dart & Flutter: dart.dev/learn, docs.flutter.dev/learn",
        "Git ও GitHub: Free Git Book (git-scm.com/book)",
        "Cyber Security: NIST (csrc.nist.gov), OWASP (owasp.org), Cisco Networking Academy (netacad.com), CISA (cisa.gov)",
        "Cyber Security বই: Computer Security: The Foundations (free PDF), UC Berkeley CS 161 textbook (textbook.cs161.org)"
    )

    /** The whole course as text, for the assistant to know and teach from. */
    fun asText(): String = buildString {
        append("TS Agent course (Website & Android App), about 9-12 months, 1-2 hours a day, step by step:\n")
        for (p in phases) append("${p.title} (${p.weeks} weeks): ${p.topics.joinToString(", ")}\n")
        append("Cyber Security track (defensive, legal, practise only on own systems or authorised labs):\n")
        for (p in cyberPhases) append("${p.title} (${p.weeks} weeks): ${p.topics.joinToString(", ")}\n")
        append("Sources: ${sources.joinToString("; ")}\n")
        append("When the user asks about the course, teach it step by step in simple Bangla, in this order, and use the course photos or pictures where they help.")
    }
}
